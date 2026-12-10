package com.calogie.backend.security.jwt;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.UUID;

import javax.crypto.SecretKey;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jws;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

// JwtProvider의 Access Token 생성 및 서명 기능을 검증하는 테스트
// 발급된 JWT의 서명 알고리즘, Claim 정보 및 토큰 식별자의 고유성을 검증
public class JwtProviderTest {

    private JwtProvider jwtProvider;
    private SecretKey secretKey;

    // 각 테스트 실행 전 JWT 발급에 필요한 테스트용 설정 및 비밀키 초기화
    @BeforeEach
    void setUp() {

        byte[] keyBytes = new byte[32];
        String encodedKey = Base64.getEncoder().encodeToString(keyBytes);

        JwtProperties jwtProperties = new JwtProperties(
                encodedKey,
                Duration.ofMinutes(30));

        secretKey = Keys.hmacShaKeyFor(keyBytes);

        jwtProvider = new JwtProvider(jwtProperties, secretKey);
    }

    // 정상적인 Access Token 생성 및 서명 검증
    // 서명 알고리즘과 사용자 식별자, 토큰 고유 식별자 등 Claim 정보 확인
    @Test
    @DisplayName("Access Token이 정상적으로 생성되고 서명 검증에 성공해야 한다.")
    void generateAccessToken() {

        // given
        Long userId = 1L;

        // when
        String token = jwtProvider.generateAccessToken(userId);

        // then

        // 생성된 JWT 문자열이 null, 빈 문자열, 공백이 아닌지 검증
        assertThat(token).isNotBlank();

        // 서명 검증에 사용할 비밀키를 지정하고 JwtParser 생성
        // parseSignedClaims()를 통해 실제 JWT 파싱 및 서명 검증 수행
        Jws<Claims> parsedToken = Jwts.parser()
            .verifyWith(secretKey)
            .build()
            .parseSignedClaims(token);

        // JWT Header에서 서명 알고리즘을 조회하여 HS256인지 검증
        String algorithm = parsedToken.getHeader().getAlgorithm();
        assertThat(algorithm).isEqualTo("HS256");

        // JWT Payload에 포함된 Claims 객체 조회
        Claims claims = parsedToken.getPayload();

        // 사용자 식별자(sub) 일치 여부 검증
        assertThat(claims.getSubject()).isEqualTo("1");

        // 토큰 고유 식별자(jti) 존재 여부 검증
        assertThat(claims.getId()).isNotBlank();

        // 발급 시각(iat) 및 만료 시각(exp) 존재 여부 검증
        assertThat(claims.getIssuedAt()).isNotNull();
        assertThat(claims.getExpiration()).isNotNull();
    }

    // Access Token의 발급 시각 및 만료 시각 검증
    // 실제 발급 시점의 범위와 설정된 토큰 유효 시간 일치 여부 확인
    @Test
    @DisplayName("Access Token의 발급 시각과 만료 시각의 차이는 30분이어야 한다.")
    void accessTokenExpiration() {

        // given
        Long userId = 1L;

        // JWT의 시간 관련 Claim은 초 단위로 저장되므로
        // truncatedTo()를 사용하여 비교 기준을 초 단위로 통일
        Instant before = Instant.now().truncatedTo(ChronoUnit.SECONDS);

        // when

        // 토큰 발급
        String token = jwtProvider.generateAccessToken(userId);

        // 토큰 발급 이후 시각
        Instant after = Instant.now().truncatedTo(ChronoUnit.SECONDS);

        // then

        // JWT 파싱 및 서명 검증 수행
        Jws<Claims> parsedToken = Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token);

        // JWT Payload에 포함된 Claims 객체 조회
        Claims claims = parsedToken.getPayload();

        // 시간 차이 계산 및 시점 비교를 위해 Date를 Instant 타입으로 변환
        Instant issuedAt = claims.getIssuedAt().toInstant();
        Instant expiresAt = claims.getExpiration().toInstant();

        // 실제 발급 시각이 토큰 생성 직전과 직후의 범위에 존재하는지 검증
        assertThat(issuedAt).isBetween(before, after);

        // 만료 시각이 발급 시각보다 이후인지 검증
        assertThat(expiresAt).isAfter(issuedAt);

        // Duration.between()은 Temporal 타입을 매개변수로 받음
        // Instant는 Temporal 인터페이스를 구현하므로 전달 가능
        // 발급 시각과 만료 시각 사이의 시간 차이가 30분인지 검증
        Duration duration = Duration.between(issuedAt, expiresAt);
        assertThat(duration).isEqualTo(Duration.ofMinutes(30));
    }

    // 동일한 사용자에게 여러 Access Token을 발급했을 때 jti 고유성 검증
    // 각 토큰의 사용자 식별자는 동일하고 토큰 식별자는 서로 다른지 확인
    @Test
    @DisplayName("동일한 사용자에게 Access Token을 여러 번 발급해도 jti는 서로 달라야 한다.")
    void uniqueJwtId() {

        // given
        Long userId = 1L;

        // when
        String firstToken = jwtProvider.generateAccessToken(userId);
        String secondToken = jwtProvider.generateAccessToken(userId);

        // then

        // 각각의 JWT 파싱 및 서명 검증 수행
        Jws<Claims> firstParsedToken = Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(firstToken);

        Jws<Claims> secondParsedToken = Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(secondToken);

        // 각 JWT Payload에 포함된 Claims 객체 조회
        Claims firstClaims = firstParsedToken.getPayload();
        Claims secondClaims = secondParsedToken.getPayload();

        // 두 토큰의 사용자 식별자가 발급 대상 사용자 ID와 일치하는지 검증
        assertThat(firstClaims.getSubject()).isEqualTo(userId.toString());
        assertThat(secondClaims.getSubject()).isEqualTo(userId.toString());

        // jti 존재 여부 검증
        assertThat(firstClaims.getId()).isNotBlank();
        assertThat(secondClaims.getId()).isNotBlank();

        // UUID 객체로 변환한 후 다시 문자열로 변환하여
        // 표준 UUID 문자열 형식과 일치하는지 검증
        assertThat(UUID.fromString(firstClaims.getId()).toString()).isEqualTo(firstClaims.getId());
        assertThat(UUID.fromString(secondClaims.getId()).toString()).isEqualTo(secondClaims.getId());

        // 동일한 사용자에게 발급된 토큰이라도 jti가 서로 다른지 검증
        assertThat(firstClaims.getId()).isNotEqualTo(secondClaims.getId());

        // 최종적으로 생성된 JWT 문자열도 서로 다른지 검증
        assertThat(firstToken).isNotEqualTo(secondToken);
    }
}
