package com.calogie.backend.security.jwt;

import java.time.Duration;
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

    // 사용자 식별자와 발급 기준 시각을 기반으로 Access Token 생성 및 서명
    // 최대 세션 만료 시각을 초과하지 않도록 만료 시각을 제한한 JWT 문자열 반환
    public String generateAccessToken(Long userId, Instant issuedAt, Instant sessionExpiresAt) {

        // issuedAt: 현재 Access Token을 발급하려는 시각
        // sessionExpiresAt: 최초 로그인 시 결정된 최대 세션 만료 시각

        // 토큰 발급 시각의 초 단위 정밀도 검증
        // 정규화되지 않은 시각이 전달되면 시간 관리 정책 위반으로 예외 발생
        if (issuedAt.getNano() != 0) {
            throw new IllegalArgumentException(
                    "토큰 발급 시각은 초 단위로 정규화되어야 합니다.");
        }

        // 최대 세션 만료 시각의 초 단위 정밀도 검증
        // 최대 세션 만료 시각에 초 미만의 값이 포함되면 예외 발생
        if (sessionExpiresAt.getNano() != 0) {
            throw new IllegalArgumentException(
                "최대 세션 만료 시각은 초 단위여야 합니다."
            );
        }

        // 현재 발급 시각이 최대 세션 만료 시각보다 이전인지 검증
        // 두 시각이 동일하거나 발급 시각이 이후라면 이미 세션이 만료된 상태이므로
        // 새로운 Access Token을 발급할 수 없도록 예외 발생
        if (!issuedAt.isBefore(sessionExpiresAt)) {
            throw new IllegalArgumentException(
                    "토큰 발급 시각은 최대 세션 만료 시각보다 이전이어야 합니다.");
        }

        // JwtProperties에 설정된 Access Token 기본 유효 기간(30분) 조회
        Duration accessTokenExpiration = jwtProperties.accessTokenExpiration();

        // 현재 Access Token 발급 시각에 기본 유효 기간(30분)을 더하여
        // 최대 세션 만료 시각을 고려하기 전의 기본 토큰 만료 시각 계산
        Instant defaultExpiresAt = issuedAt.plus(accessTokenExpiration);

        // 최대 세션 만료 정책을 적용한 실제 Access Token 만료 시각을 저장할 변수
        Instant expiresAt;

        // 기본 토큰 만료 시각이 최대 세션 만료 시각을 초과하는지 검증
        if (defaultExpiresAt.isAfter(sessionExpiresAt)) {

            // 기본 유효 기간(30분)을 모두 부여하면 최대 세션 만료 시각을 초과하므로
            // 최대 세션 만료 시각을 실제 Access Token 만료 시각으로 설정
            expiresAt = sessionExpiresAt;

        } else {

            // 기본 토큰 만료 시각이 최대 세션 만료 시각보다 이전이거나 동일하므로
            // 기본 토큰 만료 시각을 실제 Access Token 만료 시각으로 설정
            expiresAt = defaultExpiresAt;

        }

        // JJWT의 시간 관련 Claim 설정을 위해 Instant를 Date로 변환
        Date issuedAtDate = Date.from(issuedAt);
        Date expiresAtDate = Date.from(expiresAt);

        // JWT마다 고유한 식별자(jti)를 부여하기 위해 UUID 생성
        String jti = UUID.randomUUID().toString();

        // JWT의 sub Claim에 사용할 사용자 식별자를 문자열로 변환
        String subject = userId.toString();

        // JWT의 Payload 구성 및 HS256 알고리즘을 활용한 서명
        String token = Jwts.builder()
                .subject(subject) // sub: 사용자 식별자
                .id(jti) // jti: 토큰 고유 식별자
                .issuedAt(issuedAtDate) // iat: 발급 시각
                .expiration(expiresAtDate) // exp: 만료 시각
                .signWith(secretKey, Jwts.SIG.HS256) // 서명 키 및 알고리즘 지정
                .compact(); // 서명된 JWT 문자열 생성

        return token;

    }

}