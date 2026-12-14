package com.calogie.backend.security.refresh;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Duration;
import java.time.Instant;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

// Refresh Token 및 최대 세션 만료 시각 계산 기능 검증
// 기본 유효 기간, 최대 세션 만료 시각 제한 및 만료 경계값 확인
public class RefreshTokenExpirationCalculatorTest {

    // Spring Context를 실행하지 않고 테스트에 필요한 설정 객체 직접 생성
    // Refresh Token 기본 유효 기간 14일, 최대 세션 유지 기간 30일 설정
    private final RefreshTokenProperties refreshTokenProperties = new RefreshTokenProperties(
            Duration.ofDays(14),
            Duration.ofDays(30));

    // 생성자를 통해 테스트용 설정 객체를 전달하여 Calculator 생성
    private final RefreshTokenExpirationCalculator expirationCalculator = new RefreshTokenExpirationCalculator(
            refreshTokenProperties);

    // 최대 세션 만료 시각 계산 기능 검증
    // 최초 로그인 시각에 설정된 최대 세션 유지 기간이 더해지는지 확인
    @Test
    @DisplayName("최대 세션 만료 시각은 최초 로그인 시각으로부터 30일 이후여야 한다.")
    void calculateSessionExpiresAt() {

        // given

        // 최초 로그인 시각을 고정하여 테스트 데이터 준비
        Instant issuedAt = Instant.parse("2026-12-14T08:00:00Z");

        // 최초 로그인 시각으로부터 30일이 지난 기대 만료 시각 설정
        Instant expectedSessionExpiresAt = Instant.parse("2027-01-13T08:00:00Z");

        // when

        // 최초 로그인 시각을 전달하여 실제 최대 세션 만료 시각 계산
        Instant actualSessionExpiresAt = expirationCalculator.calculateSessionExpiresAt(issuedAt);

        // then

        // 실제 계산된 최대 세션 만료 시각과 기대 만료 시각이 동일한지 검증
        assertThat(actualSessionExpiresAt).isEqualTo(expectedSessionExpiresAt);
    }

    // Refresh Token의 기본 만료 시각 계산 기능 검증
    // 최대 세션 만료 시각을 초과하지 않으면 기본 유효 기간이 적용되는지 확인
    @Test
    @DisplayName("최대 세션 만료 시각을 초과하지 않으면 Refresh Token의 기본 유효 기간이 적용되어야 한다.")
    void calculateRefreshTokenExpiresAt() {

        // given
        Instant issuedAt = Instant.parse("2026-12-14T08:00:00Z");

        // 최초 로그인 시 결정된 최대 세션 만료 시각 설정
        Instant sessionExpiresAt = Instant.parse("2027-01-13T08:00:00Z");

        // Refresh Token 발급 시각으로부터 14일이 지난 기대 만료 시각 설정
        Instant expectedExpiresAt = Instant.parse("2026-12-28T08:00:00Z");

        // when
        Instant actualExpiresAt = expirationCalculator.calculateRefreshTokenExpiresAt(issuedAt, sessionExpiresAt);

        // then

        // 최대 세션 만료 시각을 초과하지 않으므로 기본 유효 기간이 적용되었는지 검증
        assertThat(actualExpiresAt).isEqualTo(expectedExpiresAt);
    }

    // 최대 세션 만료 시각에 따른 Refresh Token 만료 시각 제한 검증
    // 기본 토큰 만료 시각이 최대 세션 만료 시각을 초과하면 최대 세션 만료 시각을 반환하는지 확인
    @Test
    @DisplayName("기본 Refresh Token 만료 시각이 최대 세션 만료 시각을 초과하면 최대 세션 만료 시각이 반환되어야 한다.")
    void capRefreshTokenExpiresAt() {

        // given

        // 최초 로그인 이후 20일이 지난 시점에 재발급하는 상황
        Instant issuedAt = Instant.parse("2027-01-03T08:00:00Z");

        Instant sessionExpiresAt = Instant.parse("2027-01-13T08:00:00Z");

        // 기본 만료 시각은 1월 17일이지만 최대 세션 만료 시각인
        // 1월 13일을 초과할 수 없으므로 기대값을 1월 13일로 설정
        Instant expectedExpiresAt = Instant.parse("2027-01-13T08:00:00Z");

        // when
        Instant actualExpiresAt = expirationCalculator.calculateRefreshTokenExpiresAt(issuedAt, sessionExpiresAt);

        // then

        // 기본 유효 기간이 아닌 최대 세션 만료 시각으로 제한되었는지 검증
        assertThat(actualExpiresAt).isEqualTo(expectedExpiresAt);
    }

    // Refresh Token 만료 시각과 최대 세션 만료 시각이 동일한 경계값 검증
    // 두 만료 시각이 동일하더라도 정상적으로 만료 시각이 반환되는지 확인
    @Test
    @DisplayName("기본 Refresh Token 만료 시각과 최대 세션 만료 시각이 동일하면 정상적으로 만료 시각이 반환되어야 한다.")
    void refreshTokenExpiresAtEqualsSessionExpiresAt() {

        // given

        // 최초 로그인 이후 16일이 지난 시점에 재발급하는 상황
        Instant issuedAt = Instant.parse("2026-12-30T08:00:00Z");

        Instant sessionExpiresAt = Instant.parse("2027-01-13T08:00:00Z");

        // 발급 시각에 14일을 더한 기본 만료 시각이 최대 세션 만료 시각과 동일
        Instant expectedExpiresAt = Instant.parse("2027-01-13T08:00:00Z");

        // when
        Instant actualExpiresAt = expirationCalculator.calculateRefreshTokenExpiresAt(issuedAt, sessionExpiresAt);

        // then

        // 두 만료 시각이 동일한 경계에서도 예외 없이 올바른 만료 시각이 반환되는지 검증
        assertThat(actualExpiresAt).isEqualTo(expectedExpiresAt);
    }

    // 발급 시각과 최대 세션 만료 시각이 동일한 경계값 검증
    // 최대 세션 만료 시각에 도달하면 새로운 토큰을 발급할 수 없는지 확인
    @Test
    @DisplayName("Refresh Token 발급 시각과 최대 세션 만료 시각이 동일하면 예외가 발생해야 한다.")
    void issuedAtEqualsSessionExpiresAt() {

        // given

        // 발급 시각과 최대 세션 만료 시각을 동일하게 설정
        Instant issuedAt = Instant.parse("2027-01-13T08:00:00Z");

        Instant sessionExpiresAt = Instant.parse("2027-01-13T08:00:00Z");

        // when

        // assertThrows 내부에서 테스트 대상 메서드를 실행하여
        // 기대한 예외 타입이 발생하는지 검증하고 발생한 예외 객체 반환
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> expirationCalculator.calculateRefreshTokenExpiresAt(issuedAt, sessionExpiresAt));

        // then

        // 최대 세션 만료 시각에 도달하여 발생한 예외인지 메시지 검증
        assertThat(exception.getMessage())
                .isEqualTo("토큰 발급 시각은 최대 세션 만료 시각보다 이전이어야 합니다.");

    }

    // 최대 세션 만료 이후의 Refresh Token 발급 제한 검증
    // 이미 최대 세션이 만료된 경우 새로운 토큰을 발급할 수 없는지 확인
    @Test
    @DisplayName("Refresh Token 발급 시각이 최대 세션 만료 시각보다 이후라면 예외가 발생해야 한다.")
    void issuedAtAfterSessionExpiresAt() {

        // given

        // 최대 세션 만료 시각으로부터 하루가 지난 시점에 발급을 시도하는 상황
        Instant issuedAt = Instant.parse("2027-01-14T08:00:00Z");

        Instant sessionExpiresAt = Instant.parse("2027-01-13T08:00:00Z");

        // when
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> expirationCalculator.calculateRefreshTokenExpiresAt(issuedAt, sessionExpiresAt));

        // then

        // 최대 세션이 이미 만료되어 발생한 예외인지 메시지 검증
        assertThat(exception.getMessage())
                .isEqualTo("토큰 발급 시각은 최대 세션 만료 시각보다 이전이어야 합니다.");
                
    }

}