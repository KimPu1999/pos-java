package com.pos.system.common.tenant;

import jakarta.servlet.*; import jakarta.servlet.http.*;
import org.springframework.core.Ordered; import org.springframework.core.annotation.Order; import org.springframework.jdbc.core.JdbcTemplate; import org.springframework.security.core.context.SecurityContextHolder; import org.springframework.security.oauth2.jwt.Jwt; import org.springframework.stereotype.Component; import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException; import java.util.UUID;

@Component @Order(Ordered.LOWEST_PRECEDENCE)
public class TenantResolverFilter extends OncePerRequestFilter {
    private final JdbcTemplate jdbc; public TenantResolverFilter(JdbcTemplate jdbc){this.jdbc=jdbc;}
    @Override protected void doFilterInternal(HttpServletRequest request,HttpServletResponse response,FilterChain chain)throws ServletException,IOException{
        try { var authentication=SecurityContextHolder.getContext().getAuthentication(); if(authentication!=null&&authentication.getPrincipal() instanceof Jwt jwt&&jwt.hasClaim("tenant_id")){UUID user=UUID.fromString(jwt.getSubject()),tenant=UUID.fromString(jwt.getClaimAsString("tenant_id")); Boolean allowed=jdbc.queryForObject("SELECT EXISTS(SELECT 1 FROM business_memberships bm JOIN businesses b ON b.id=bm.business_id WHERE bm.business_id=? AND bm.user_id=? AND bm.status='ACTIVE' AND b.status='ACTIVE')",Boolean.class,tenant,user); if(!Boolean.TRUE.equals(allowed)){response.sendError(403,"Tenant access denied");return;} TenantContextHolder.set(tenant);} chain.doFilter(request,response); } finally {TenantContextHolder.clear();}
    }
}
