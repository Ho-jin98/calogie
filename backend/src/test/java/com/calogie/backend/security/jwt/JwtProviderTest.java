package com.calogie.backend.security.jwt;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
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
// JWT Claim 정보, 토큰 식별자의 고유성 및 최대 세션 만료 정책 검증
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

        // 고정된 토큰 발급 시각 및 최대 세션 만료 시각 설정
        Instant issuedAt = Instant.parse("2026-12-14T08:00:00Z");
        Instant sessionExpiresAt = Instant.parse("2027-01-13T08:00:00Z");

        // when
        String token = jwtProvider.generateAccessToken(
                userId, issuedAt, sessionExpiresAt);

        // then

        // 생성된 JWT 문자열이 null, 빈 문자열, 공백이 아닌지 검증
        assertThat(token).isNotBlank();

        // 고정된 발급 시각을 파싱 기준 시각으로 사용하여 JWT 서명 및 유효성 검증
        Jws<Claims> parsedToken = parseToken(token, issuedAt);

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

    // Access Token의 발급 시각 및 기본 만료 시각 검증
    // 전달한 발급 시각과 JWT Claim 정보 및 기본 유효 기간 일치 여부 확인
    @Test
    @DisplayName("Access Token의 발급 시각과 만료 시각의 차이는 30분이어야 한다.")
    void accessTokenExpiration() {

        // given
        Long userId = 1L;

        Instant issuedAt = Instant.parse("2026-12-14T08:00:00Z");
        Instant sessionExpiresAt = Instant.parse("2027-01-13T08:00:00Z");

        // 기본 유효 기간인 30분이 적용된 기대 만료 시각 설정
        Instant expectedExpiresAt = Instant.parse("2026-12-14T08:30:00Z");

        // when
        String token = jwtProvider.generateAccessToken(
                userId, issuedAt, sessionExpiresAt);

        // then
        Jws<Claims> parsedToken = parseToken(token, issuedAt);

        Claims claims = parsedToken.getPayload();

        // JWT에 기록된 시간 관련 Claim을 Date에서 Instant로 변환
        Instant actualIssuedAt = claims.getIssuedAt().toInstant();
        Instant actualExpiresAt = claims.getExpiration().toInstant();

        // 외부에서 전달한 발급 시각이 JWT의 iat Claim에 정확하게 반영되었는지 검증
        assertThat(actualIssuedAt).isEqualTo(issuedAt);

        // 기본 유효 기간이 적용된 기대 만료 시각과 일치하는지 검증
        assertThat(actualExpiresAt).isEqualTo(expectedExpiresAt);

        // 만료 시각이 발급 시각보다 이후인지 검증
        assertThat(actualExpiresAt).isAfter(actualIssuedAt);

        // 발급 시각과 만료 시각 사이의 시간 차이가 30분인지 검증
        Duration duration = Duration.between(actualIssuedAt, actualExpiresAt);
        assertThat(duration).isEqualTo(Duration.ofMinutes(30));
    }

    // 동일한 사용자에게 여러 Access Token을 발급했을 때 jti 고유성 검증
    // 각 토큰의 사용자 식별자는 동일하고 토큰 식별자는 서로 다른지 확인
    @Test
    @DisplayName("동일한 사용자에게 Access Token을 여러 번 발급해도 jti는 서로 달라야 한다.")
    void uniqueJwtId() {

        // given
        Long userId = 1L;

        Instant issuedAt = Instant.parse("2026-12-14T08:00:00Z");
        Instant sessionExpiresAt = Instant.parse("2027-01-13T08:00:00Z");

        // when

        // 사용자 ID와 발급 시각, 최대 세션 만료 시각이 동일한 두 토큰 생성
        String firstToken = jwtProvider.generateAccessToken(
                userId, issuedAt, sessionExpiresAt);

        String secondToken = jwtProvider.generateAccessToken(
                userId, issuedAt, sessionExpiresAt);

        // then
        Jws<Claims> firstParsedToken = parseToken(firstToken, issuedAt);
        Jws<Claims> secondParsedToken = parseToken(secondToken, issuedAt);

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
        assertThat(UUID.fromString(firstClaims.getId()).toString())
                .isEqualTo(firstClaims.getId());

        assertThat(UUID.fromString(secondClaims.getId()).toString())
                .isEqualTo(secondClaims.getId());

        // 동일한 사용자 및 발급 시각으로 생성된 토큰이라도 jti가 서로 다른지 검증
        assertThat(firstClaims.getId()).isNotEqualTo(secondClaims.getId());

        // 최종적으로 생성된 JWT 문자열도 서로 다른지 검증
        assertThat(firstToken).isNotEqualTo(secondToken);
    }

    // 최대 세션 만료 시각에 따른 Access Token 만료 시각 제한 검증
    // 기본 토큰 만료 시각이 최대 세션 만료 시각을 초과하면 제한되는지 확인
    @Test
    @DisplayName("Access Token의 기본 만료 시각이 최대 세션 만료 시각을 초과하면 제한되어야 한다.")
    void capAccessTokenExpiresAt() {

        // given
        Long userId = 1L;

        // 최대 세션 만료까지 10분만 남은 시점에 토큰을 발급하는 상황
        Instant issuedAt = Instant.parse("2027-01-13T07:50:00Z");
        Instant sessionExpiresAt = Instant.parse("2027-01-13T08:00:00Z");

        // 기본 만료 시각은 08:20이지만 최대 세션 만료 시각인
        // 08:00을 초과할 수 없으므로 기대값을 08:00으로 설정
        Instant expectedExpiresAt = Instant.parse("2027-01-13T08:00:00Z");

        // when
        String token = jwtProvider.generateAccessToken(
                userId, issuedAt, sessionExpiresAt);

        // then
        Jws<Claims> parsedToken = parseToken(token, issuedAt);

        Claims claims = parsedToken.getPayload();

        Instant actualIssuedAt = claims.getIssuedAt().toInstant();
        Instant actualExpiresAt = claims.getExpiration().toInstant();

        // 전달한 발급 시각이 JWT의 iat Claim에 반영되었는지 검증
        assertThat(actualIssuedAt).isEqualTo(issuedAt);

        // JWT의 exp Claim이 최대 세션 만료 시각으로 제한되었는지 검증
        assertThat(actualExpiresAt).isEqualTo(expectedExpiresAt);

        // 기본 유효 기간인 30분이 아닌 남은 세션 유지 기간인 10분이 적용되었는지 검증
        Duration duration = Duration.between(actualIssuedAt, actualExpiresAt);
        assertThat(duration).isEqualTo(Duration.ofMinutes(10));
    }

    // Access Token 기본 만료 시각과 최대 세션 만료 시각이 동일한 경계값 검증
    // 두 만료 시각이 동일하더라도 정상적으로 토큰이 발급되는지 확인
    @Test
    @DisplayName("Access Token의 기본 만료 시각과 최대 세션 만료 시각이 동일하면 정상적으로 발급되어야 한다.")
    void accessTokenExpiresAtEqualsSessionExpiresAt() {

        // given
        Long userId = 1L;

        // 최대 세션 만료까지 정확히 30분이 남은 시점에 토큰을 발급하는 상황
        Instant issuedAt = Instant.parse("2027-01-13T07:30:00Z");
        Instant sessionExpiresAt = Instant.parse("2027-01-13T08:00:00Z");

        // 기본 만료 시각과 최대 세션 만료 시각이 동일
        Instant expectedExpiresAt = Instant.parse("2027-01-13T08:00:00Z");

        // when
        String token = jwtProvider.generateAccessToken(
                userId, issuedAt, sessionExpiresAt);

        // then
        Jws<Claims> parsedToken = parseToken(token, issuedAt);

        Claims claims = parsedToken.getPayload();

        Instant actualIssuedAt = claims.getIssuedAt().toInstant();
        Instant actualExpiresAt = claims.getExpiration().toInstant();

        // 두 만료 시각이 동일한 경계에서도 올바른 만료 시각이 기록되는지 검증
        assertThat(actualIssuedAt).isEqualTo(issuedAt);
        assertThat(actualExpiresAt).isEqualTo(expectedExpiresAt);

        // 기본 유효 기간인 30분이 모두 적용되었는지 검증
        Duration duration = Duration.between(actualIssuedAt, actualExpiresAt);
        assertThat(duration).isEqualTo(Duration.ofMinutes(30));
    }

    // 발급 시각과 최대 세션 만료 시각이 동일한 경계값 검증
    // 최대 세션 만료 시각에 도달하면 새로운 Access Token을 발급할 수 없는지 확인
    @Test
    @DisplayName("Access Token 발급 시각과 최대 세션 만료 시각이 동일하면 예외가 발생해야 한다.")
    void issuedAtEqualsSessionExpiresAt() {

        // given
        Long userId = 1L;

        Instant issuedAt = Instant.parse("2027-01-13T08:00:00Z");
        Instant sessionExpiresAt = Instant.parse("2027-01-13T08:00:00Z");

        // when

        // 최대 세션 만료 시각에 도달한 상태에서 토큰 발급 시 예외가 발생하는지 검증
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> jwtProvider.generateAccessToken(
                        userId, issuedAt, sessionExpiresAt));

        // then
        assertThat(exception.getMessage())
                .isEqualTo("토큰 발급 시각은 최대 세션 만료 시각보다 이전이어야 합니다.");
    }

    // 최대 세션 만료 이후의 Access Token 발급 제한 검증
    // 이미 최대 세션이 만료된 경우 새로운 Access Token을 발급할 수 없는지 확인
    @Test
    @DisplayName("Access Token 발급 시각이 최대 세션 만료 시각보다 이후라면 예외가 발생해야 한다.")
    void issuedAtAfterSessionExpiresAt() {

        // given
        Long userId = 1L;

        // 최대 세션 만료 시각으로부터 1분이 지난 시점에 발급을 시도하는 상황
        Instant issuedAt = Instant.parse("2027-01-13T08:01:00Z");
        Instant sessionExpiresAt = Instant.parse("2027-01-13T08:00:00Z");

        // when
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> jwtProvider.generateAccessToken(
                        userId, issuedAt, sessionExpiresAt));

        // then

        // 최대 세션이 이미 만료되어 발생한 예외인지 메시지 검증
        assertThat(exception.getMessage())
                .isEqualTo("토큰 발급 시각은 최대 세션 만료 시각보다 이전이어야 합니다.");
    }

    // 정규화되지 않은 Access Token 발급 시각에 대한 검증
    // 발급 시각에 초 미만의 값이 포함되면 토큰 생성이 차단되는지 확인
    @Test
    @DisplayName("토큰 발급 시각이 초 단위로 정규화되지 않았다면 예외가 발생해야 한다.")
    void invalidIssuedAtPrecision() {

        // given
        Long userId = 1L;

        // 발급 시각에 초 미만의 값을 포함하여 정밀도 정책 위반 상황 구성
        Instant issuedAt = Instant.parse("2026-12-15T08:00:00.123456789Z");
        Instant sessionExpiresAt = Instant.parse("2027-01-14T08:00:00Z");

        // when & then
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> jwtProvider.generateAccessToken(userId, issuedAt, sessionExpiresAt));

        // 발급 시각의 정밀도 검증에 의해 예외가 발생했는지 확인
        assertThat(exception.getMessage()).isEqualTo("토큰 발급 시각은 초 단위로 정규화되어야 합니다.");
    }

    // 최대 세션 만료 시각의 정밀도 검증
    // 최대 세션 만료 시각에 초 미만의 값이 포함되면 토큰 생성이 차단되는지 확인
    @Test
    @DisplayName("최대 세션 만료 시각이 초 단위가 아니라면 예외가 발생해야 한다.")
    void invalidSessionExpiresAtPrecision() {

        // given
        Long userId = 1L;

        Instant issuedAt = Instant.parse("2026-12-15T08:00:00Z");

        // 최대 세션 만료 시각에 초 미만의 값을 포함하여 정밀도 정책 위반 상황 구성
        Instant sessionExpiresAt = Instant.parse("2027-01-14T08:00:00.123456789Z");

        // when & then
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> jwtProvider.generateAccessToken(userId, issuedAt, sessionExpiresAt));

        // 최대 세션 만료 시각의 정밀도 검증에 의해 예외가 발생했는지 확인
        assertThat(exception.getMessage())
                .isEqualTo("최대 세션 만료 시각은 초 단위여야 합니다.");

    }

    // 최대 세션 만료 시각까지 1초가 남은 경우의 경계값 검증
    // 최소 발급 가능 시간 범위에서도 최대 세션 만료 정책이 정상적으로 적용되는지 확인
    @Test
    @DisplayName("발급 기준 시각부터 최대 세션 만료까지 1초가 남았다면 Access Token이 정상적으로 생성되어야 한다.")
    void oneSecondRemainingSession() {

        // given
        Long userId = 1L;

        Instant issuedAt = Instant.parse("2027-01-14T07:59:59Z");
        Instant sessionExpiresAt = Instant.parse("2027-01-14T08:00:00Z");

        // when
        String token = jwtProvider.generateAccessToken(userId, issuedAt, sessionExpiresAt);

        Jws<Claims> parsedToken = parseToken(token, issuedAt);
        Claims claims = parsedToken.getPayload();

        // then
        assertThat(claims.getIssuedAt().toInstant()).isEqualTo(issuedAt);
        assertThat(claims.getExpiration().toInstant()).isEqualTo(sessionExpiresAt);

        // 발급 시각과 실제 만료 시각의 차이가 1초인지 검증
        Duration actualExpiration = Duration.between(
                claims.getIssuedAt().toInstant(),
                claims.getExpiration().toInstant());

        assertThat(actualExpiration).isEqualTo(Duration.ofSeconds(1));

    }

    // 테스트에서 반복적으로 사용되는 JWT 파싱 및 서명 검증 로직
    // 전달받은 기준 시각을 사용하여 실제 시스템 시간에 영향을 받지 않도록 설정
    private Jws<Claims> parseToken(String token, Instant currentTime) {

        Jws<Claims> parsedToken = Jwts.parser()
                .verifyWith(secretKey)
                .clock(() -> Date.from(currentTime))
                .build()
                .parseSignedClaims(token);

        return parsedToken;
    }

}