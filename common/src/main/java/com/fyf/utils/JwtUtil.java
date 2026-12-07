package com.fyf.utils;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import org.apache.commons.lang3.StringUtils;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Date;

public class JwtUtil {
    private static String SECRET;

    public static void setSecret(String secret) {
        secret = secret == null ? null : secret.trim();
        if (secret == null || secret.isEmpty() || secret.length() < 32) {
            throw new IllegalStateException("JWT_SECRET 未配置或长度不足 32 位");
        }
        SECRET = secret;
    }

    private static final long EXPIRATION_TIME = 2 * 60 * 60 * 1000;
    private static final long REFRESH_TIME = 24 * 60 * 60 * 1000;

    private static SecretKey getSecretKey() {
        if (SECRET == null || SECRET.isEmpty()) {
            throw new IllegalStateException("JWT 密钥未初始化，请检查 JwtConfig 是否加载成功");
        }
        byte[] keyBytes = SECRET.getBytes(StandardCharsets.UTF_8);
        return new SecretKeySpec(keyBytes, SignatureAlgorithm.HS256.getJcaName());
    }

    public static String createToken(Long userId){
        Date now = new Date();
        Date expiryDate = new Date(now.getTime() + EXPIRATION_TIME);
        return Jwts.builder()
                .setSubject(userId.toString())
                .setIssuedAt(now)
                .setExpiration(expiryDate)
                .signWith(getSecretKey(),SignatureAlgorithm.HS256)
                .compact();
    }

    public static String refreshToken(Long userId){
        Date now = new Date();
        Date expiryDate = new Date(now.getTime() + REFRESH_TIME);
        return Jwts.builder()
                .setSubject(userId.toString())
                .setIssuedAt(now)
                .setExpiration(expiryDate)
                .signWith(getSecretKey(),SignatureAlgorithm.HS256)
                .compact();
    }

    public static Long getExpireTime(){
        return System.currentTimeMillis() + EXPIRATION_TIME;
    }

    public static Long getUserIdByToken(String token){
        if(StringUtils.isBlank(token)){
            return null;
        }
        try{
            Claims claims = Jwts.parserBuilder()
                    .setSigningKey(getSecretKey())
                    .build()
                    .parseClaimsJws(token)
                    .getBody();
            return Long.parseLong(claims.getSubject());
        }catch (Exception e){
            return null;
        }
    }

    public static boolean verifyToken(String token){
        if(StringUtils.isBlank(token)){
            return false;
        }try{
            Jwts.parserBuilder()
                    .setSigningKey(getSecretKey())
                    .build()
                    .parseClaimsJws(token);
            return true;
        }catch (ExpiredJwtException e){
            return false;
        }catch (Exception e){
            return false;
        }
    }
}
