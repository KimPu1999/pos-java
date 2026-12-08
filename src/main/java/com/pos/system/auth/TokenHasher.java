package com.pos.system.auth;
import java.nio.charset.StandardCharsets; import java.security.MessageDigest; import java.util.Base64;
public final class TokenHasher { private TokenHasher(){} public static String hash(String value){try{return Base64.getUrlEncoder().withoutPadding().encodeToString(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));}catch(Exception e){throw new IllegalStateException(e);}} }
