package com.calogie.backend.security.jwt;

import java.time.Instant;
import java.util.Date;
import java.util.UUID;

import javax.crypto.SecretKey;

import org.springframework.stereotype.Component;

import io.jsonwebtoken.Jwts;
import lombok.RequiredArgsConstructor;

// JWT 생성 및 서명, 파싱과 유효성 검증을 담당하는 클래스
// 외부 설정값과 SecretKey를 기반으로 JWT 관련 기능을 제공
@Component
@RequiredArgsConstructor
public class JwtProvider {

    private final JwtProperties jwtProperties;
    private final SecretKey secretKey;

    // 사용자 식별자를 기반으로 Access Token 생성 및 서명
    // 토큰 고유 식별자와 발급 시간, 만료 시간을 포함한 JWT 문자열 반환
    public String generateAccessToken(Long userId) {

        // 현재 시각 조회
        Instant now = Instant.now();

        // Access Token 만료 시각 계산
        // 현재 시점에 Duration(30분)을 더하여 만료 시점 계산
        Instant expiration = now.plus(jwtProperties.accessTokenExpiration());

        // JJWT의 시간 관련 Claim 설정을 위해 Instant를 Date로 변환
        Date issuedAt = Date.from(now);
        Date expiresAt = Date.from(expiration);

        // jti 생성
        // jti -> JWT의 고유 식별자
        String jti = UUID.randomUUID().toString();

        // JWT의 sub Claim에 사용할 사용자 식별자를 문자열로 변환
        String subject = userId.toString();

        // JWT의 Payload 구성 및 HS256 알고리즘을 활용한 서명
        String token = Jwts.builder()
                .subject(subject)                       // sub: 사용자 식별자
                .id(jti)                                // jti: 토큰 고유 식별자
                .issuedAt(issuedAt)                     // iat: 발급 시각
                .expiration(expiresAt)                  // exp: 만료 시각
                .signWith(secretKey, Jwts.SIG.HS256)    // 서명 키 및 알고리즘 지정
                .compact();                             // 서명된 JWT 문자열 생성

        return token;
    }

}
