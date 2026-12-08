package com.pos.system.auth;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Pageable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.net.InetAddress;
import java.time.Duration;
import java.time.Instant;
import java.util.*;

@Service
public class AuthService {
    private final UserRepository users; private final PasswordEncoder encoder; private final JwtEncoder jwt; private final JdbcTemplate jdbc; private final RateLimiter limiter; private final SecurityEventService events; private final MailService mail;
    private final String issuer; private final String audience; private final long accessTtl; private final long refreshTtl; private final int maxAttempts; private final Duration lockDuration; private final String frontendUrl;
    public AuthService(UserRepository users, PasswordEncoder encoder, JwtEncoder jwt, JdbcTemplate jdbc, RateLimiter limiter, SecurityEventService events, MailService mail,
                       @Value("${app.jwt.issuer:http://localhost:8080}") String issuer,@Value("${app.jwt.audience:pos-api}") String audience,@Value("${app.jwt.access-token-ttl:900}") long accessTtl,@Value("${app.jwt.refresh-token-ttl:2592000}") long refreshTtl,@Value("${app.security.login-max-attempts:5}") int maxAttempts,@Value("${app.security.login-lock-duration:PT15M}") Duration lockDuration,@Value("${app.frontend-url:http://localhost:3000}") String frontendUrl){this.users=users;this.encoder=encoder;this.jwt=jwt;this.jdbc=jdbc;this.limiter=limiter;this.events=events;this.mail=mail;this.issuer=issuer;this.audience=audience;this.accessTtl=accessTtl;this.refreshTtl=refreshTtl;this.maxAttempts=maxAttempts;this.lockDuration=lockDuration;this.frontendUrl=frontendUrl;}

    @Transactional
    public AuthDtos.MessageResponse register(AuthDtos.RegisterRequest r, String ip) {
        if(!limiter.allow("register:ip:"+ip,5,Duration.ofHours(1))) throw tooMany();
        validatePasswords(r.password(),r.passwordConfirmation()); String email=normalize(r.email());
        if(users.existsByNormalizedEmail(email)) throw new ResponseStatusException(HttpStatus.CONFLICT,"Account already exists");
        UserEntity user=new UserEntity(r.firstName().trim(),r.lastName().trim(),r.email().trim(),email,r.phone(),encoder.encode(r.password()));
        try { users.save(user); String raw=opaque(); jdbc.update("INSERT INTO email_verification_tokens(user_id,token_hash,expires_at) VALUES (?,?,?)",user.getId(),TokenHasher.hash(raw),Instant.now().plus(Duration.ofHours(24))); events.record(null,user.getId(),"USER_REGISTERED","SUCCESS",ip); mail.send(user.getEmail(),"Verify your POS account",frontendUrl+"/verify-email?token="+raw); }
        catch(DataIntegrityViolationException e){throw new ResponseStatusException(HttpStatus.CONFLICT,"Account already exists");}
        return new AuthDtos.MessageResponse("Registration accepted. Check your email to verify the account.");
    }

    @Transactional
    public AuthDtos.TokenResponse login(AuthDtos.LoginRequest r,String ip,String userAgent) {
        String email=normalize(r.email()); if(!limiter.allow("login:ip:"+ip,20,Duration.ofMinutes(1)) || !limiter.allow("login:account:"+email,10,Duration.ofMinutes(1))) throw tooMany();
        UserEntity user=users.findByNormalizedEmail(email).orElseThrow(()->unauthorized());
        if(user.getLockedUntil()!=null && user.getLockedUntil().isAfter(Instant.now())) throw unauthorized();
        if(user.getStatus()!=AccountStatus.ACTIVE || user.getEmailVerifiedAt()==null || !encoder.matches(r.password(),user.getPasswordHash())) { user.loginFailure(maxAttempts,Instant.now().plus(lockDuration)); users.save(user); events.record(null,user.getId(),"LOGIN_FAILED","DENIED",ip); throw unauthorized(); }
        user.loginSuccess(); users.save(user); UUID session=UUID.randomUUID(); Instant now=Instant.now(); Instant expires=now.plusSeconds(refreshTtl); ClientType client=parseClient(r.clientType()); jdbc.update("INSERT INTO user_sessions(id,user_id,device_label,client_type,ip_address,user_agent,expires_at,security_version) VALUES (?,?,?,?,?,?,?,?)",session,user.getId(),r.deviceLabel(),client.name(),ip,userAgent,expires,user.getSecurityVersion()); String refresh=opaque(); UUID family=UUID.randomUUID(); jdbc.update("INSERT INTO refresh_tokens(id,session_id,token_hash,family_id,expires_at) VALUES (?,?,?,?,?)",UUID.randomUUID(),session,TokenHasher.hash(refresh),family,expires); events.record(user.getId(),user.getId(),"LOGIN_SUCCESS","SUCCESS",ip); return tokens(user,session,refresh);
    }

    @Transactional
    public AuthDtos.TokenResponse refresh(String raw,String ip) {
        if(!limiter.allow("refresh:ip:"+ip,30,Duration.ofMinutes(1))) throw tooMany();
        Map<String,Object> row; try { row=jdbc.queryForMap("SELECT rt.id,rt.session_id,rt.family_id,rt.expires_at,rt.consumed_at,rt.revoked_at,s.user_id,s.expires_at AS session_expires,s.revoked_at AS session_revoked,u.security_version,u.status,u.email_verified_at FROM refresh_tokens rt JOIN user_sessions s ON s.id=rt.session_id JOIN users u ON u.id=s.user_id WHERE rt.token_hash=? FOR UPDATE",TokenHasher.hash(raw)); } catch(Exception e){throw unauthorized();}
        Instant now=Instant.now(); if(row.get("consumed_at")!=null || row.get("revoked_at")!=null) { jdbc.update("UPDATE refresh_tokens SET revoked_at=? WHERE family_id=? AND revoked_at IS NULL",now,row.get("family_id")); events.record((UUID)row.get("user_id"),(UUID)row.get("user_id"),"REFRESH_TOKEN_REUSED","DENIED",ip); throw unauthorized(); }
        if(((Instant)row.get("expires_at")).isBefore(now)||row.get("session_revoked")!=null||((Instant)row.get("session_expires")).isBefore(now)||!"ACTIVE".equals(row.get("status"))) throw unauthorized();
        UUID replacement=UUID.randomUUID(); String next=opaque(); jdbc.update("UPDATE refresh_tokens SET consumed_at=?,replaced_by=? WHERE id=? AND consumed_at IS NULL",now,replacement,row.get("id")); jdbc.update("INSERT INTO refresh_tokens(id,session_id,token_hash,family_id,expires_at) VALUES (?,?,?,?,?)",replacement,row.get("session_id"),TokenHasher.hash(next),row.get("family_id"),now.plusSeconds(refreshTtl)); UserEntity user=users.findById((UUID)row.get("user_id")).orElseThrow(()->unauthorized()); return tokens(user,(UUID)row.get("session_id"),next);
    }

    public AuthDtos.UserResponse profile(UUID id){return AuthDtos.UserResponse.from(users.findById(id).orElseThrow(()->unauthorized()));}
    @Transactional public void logout(UUID user,UUID session){jdbc.update("UPDATE user_sessions SET revoked_at=? WHERE id=? AND user_id=? AND revoked_at IS NULL",Instant.now(),session,user);jdbc.update("UPDATE refresh_tokens SET revoked_at=? WHERE session_id=? AND revoked_at IS NULL",Instant.now(),session);events.record(user,user,"SESSION_REVOKED","SUCCESS",null);}
    @Transactional public void logoutAll(UUID user){jdbc.update("UPDATE user_sessions SET revoked_at=? WHERE user_id=? AND revoked_at IS NULL",Instant.now(),user);jdbc.update("UPDATE refresh_tokens SET revoked_at=? WHERE session_id IN (SELECT id FROM user_sessions WHERE user_id=?) AND revoked_at IS NULL",Instant.now(),user);}
    @Transactional public void verifyEmail(String raw){Map<String,Object> row=jdbc.queryForMap("SELECT id,user_id,expires_at,consumed_at FROM email_verification_tokens WHERE token_hash=?",TokenHasher.hash(raw)); if(row.get("consumed_at")!=null||((Instant)row.get("expires_at")).isBefore(Instant.now()))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid verification token"); UserEntity u=users.findById((UUID)row.get("user_id")).orElseThrow(()->unauthorized());u.markVerified();users.save(u);jdbc.update("UPDATE email_verification_tokens SET consumed_at=? WHERE id=?",Instant.now(),row.get("id"));events.record(u.getId(),u.getId(),"EMAIL_VERIFIED","SUCCESS",null);}
    @Transactional public void resendVerification(String email,String ip){if(!limiter.allow("verify-resend:"+ip,5,Duration.ofHours(1)))throw tooMany();users.findByNormalizedEmail(normalize(email)).filter(u->u.getEmailVerifiedAt()==null).ifPresent(u->{String raw=opaque();jdbc.update("INSERT INTO email_verification_tokens(user_id,token_hash,expires_at) VALUES (?,?,?)",u.getId(),TokenHasher.hash(raw),Instant.now().plus(Duration.ofHours(24)));mail.send(u.getEmail(),"Verify your POS account",frontendUrl+"/verify-email?token="+raw);});}
    @Transactional public void forgotPassword(String email){users.findByNormalizedEmail(normalize(email)).ifPresent(u->{String raw=opaque();jdbc.update("INSERT INTO password_reset_tokens(user_id,token_hash,expires_at) VALUES (?,?,?)",u.getId(),TokenHasher.hash(raw),Instant.now().plus(Duration.ofMinutes(30)));mail.send(u.getEmail(),"Reset your POS password",frontendUrl+"/reset-password?token="+raw);});}
    @Transactional public void resetPassword(String raw,AuthDtos.PasswordRequest r){validatePasswords(r.password(),r.passwordConfirmation());Map<String,Object> row=jdbc.queryForMap("SELECT id,user_id,expires_at,consumed_at FROM password_reset_tokens WHERE token_hash=?",TokenHasher.hash(raw));if(row.get("consumed_at")!=null||((Instant)row.get("expires_at")).isBefore(Instant.now()))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid reset token");UserEntity u=users.findById((UUID)row.get("user_id")).orElseThrow(()->unauthorized());u.changePassword(encoder.encode(r.password()));users.save(u);jdbc.update("UPDATE password_reset_tokens SET consumed_at=? WHERE id=?",Instant.now(),row.get("id"));logoutAll(u.getId());events.record(u.getId(),u.getId(),"PASSWORD_RESET","SUCCESS",null);}
    @Transactional public void changePassword(UUID id,AuthDtos.ChangePasswordRequest r){validatePasswords(r.newPassword(),r.passwordConfirmation());UserEntity u=users.findById(id).orElseThrow(()->unauthorized());if(!encoder.matches(r.currentPassword(),u.getPasswordHash()))throw unauthorized();u.changePassword(encoder.encode(r.newPassword()));users.save(u);logoutAll(id);events.record(id,id,"PASSWORD_CHANGED","SUCCESS",null);}
    public List<AuthDtos.SessionResponse> sessions(UUID user,UUID current){return jdbc.query("SELECT id,device_label,client_type,user_agent,created_at,last_activity_at,expires_at FROM user_sessions WHERE user_id=? AND revoked_at IS NULL AND expires_at>? ORDER BY last_activity_at DESC",(rs,n)->new AuthDtos.SessionResponse(rs.getObject("id",UUID.class),rs.getString("device_label"),ClientType.valueOf(rs.getString("client_type")),rs.getString("user_agent"),rs.getTimestamp("created_at").toInstant(),rs.getTimestamp("last_activity_at").toInstant(),rs.getTimestamp("expires_at").toInstant(),rs.getObject("id",UUID.class).equals(current)),user,Instant.now());}
    @Transactional public void revokeSession(UUID user,UUID session){logout(user,session);}

    private AuthDtos.TokenResponse tokens(UserEntity u,UUID session,String refresh){Instant now=Instant.now();List<String> scopes=jdbc.query("SELECT DISTINCT p.name FROM permissions p JOIN role_permissions rp ON rp.permission_id=p.id JOIN user_roles ur ON ur.role_id=rp.role_id WHERE ur.user_id=? AND ur.active=true AND p.active=true",(rs,n)->rs.getString(1),u.getId());String access=jwt.encode(JwtEncoderParameters.from(JwtClaimsSet.builder().issuer(issuer).audience(List.of(audience)).subject(u.getId().toString()).id(UUID.randomUUID().toString()).issuedAt(now).expiresAt(now.plusSeconds(accessTtl)).claim("sid",session.toString()).claim("sv",u.getSecurityVersion()).claim("scope",scopes).build())).getTokenValue();return new AuthDtos.TokenResponse(access,refresh,"Bearer",accessTtl,u.isMfaEnabled());}
    private String normalize(String email){return email.trim().toLowerCase(Locale.ROOT);} private String opaque(){byte[] bytes=new byte[48];new java.security.SecureRandom().nextBytes(bytes);return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);} private void validatePasswords(String a,String b){if(!Objects.equals(a,b)||a.length()<12||a.chars().noneMatch(Character::isUpperCase)||a.chars().noneMatch(Character::isLowerCase)||a.chars().noneMatch(Character::isDigit))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Password does not meet policy");} private ClientType parseClient(String c){try{return c==null?ClientType.OTHER:ClientType.valueOf(c.toUpperCase(Locale.ROOT));}catch(Exception e){return ClientType.OTHER;}} private ResponseStatusException unauthorized(){return new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Authentication failed");} private ResponseStatusException tooMany(){return new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,"Too many requests");}
}
