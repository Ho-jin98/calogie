package com.calogie.backend.security.refresh;

import java.time.Duration;
import java.time.Instant;

import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;

// Refresh Token 및 최대 세션 만료 시각을 계산하는 클래스
// 슬라이딩 만료와 절대 만료 정책을 적용하여 최대 세션 유지 기간을 초과하지 않도록 제한
@Component
@RequiredArgsConstructor
public class RefreshTokenExpirationCalculator {

    private final RefreshTokenProperties refreshTokenProperties;

    // 최초 로그인 시에만 호출하여 최대 세션 만료 시각을 계산
    // 계산된 sessionExpiresAt은 Refresh Token 재발급 이후에도 변경하지 않고 유지
    public Instant calculateSessionExpiresAt(Instant issuedAt) {

        // 토큰 발급 시각의 초 단위 정밀도 검증
        // 정규화되지 않은 시각이 전달되면 시간 관리 정책 위반으로 예외 발생
        if (issuedAt.getNano() != 0) {
            throw new IllegalArgumentException(
                    "토큰 발급 시각은 초 단위로 정규화되어야 합니다.");
        }

        // RefreshTokenProperties에 설정된 최대 세션 유지 기간(30일) 조회
        Duration maxSessionDuration = refreshTokenProperties.maxSessionDuration();

        // 최초 로그인 시각(issuedAt)에 최대 세션 유지 기간(30일)을 더하여
        // 해당 로그인 세션의 최대 만료 시각 계산
        Instant sessionExpiresAt = issuedAt.plus(maxSessionDuration);

        return sessionExpiresAt;

    }

    // 최초 로그인 및 Refresh Token 재발급 시 호출하여 토큰의 실제 만료 시각 계산
    // 기본 토큰 만료 시각과 최대 세션 만료 시각을 비교하여 더 이른 시각 반환
    public Instant calculateRefreshTokenExpiresAt(
            Instant issuedAt,
            Instant sessionExpiresAt) {

        // issuedAt: 현재 Refresh Token을 발급하려는 시각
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
                    "최대 세션 만료 시각은 초 단위여야 합니다.");
        }

        // 현재 발급 시각이 최대 세션 만료 시각보다 이전인지 검증
        // 두 시각이 동일하거나 발급 시각이 이후라면 이미 세션이 만료된 상태이므로
        // 새로운 Refresh Token을 발급할 수 없도록 예외 발생
        if (!issuedAt.isBefore(sessionExpiresAt)) {
            throw new IllegalArgumentException(
                    "토큰 발급 시각은 최대 세션 만료 시각보다 이전이어야 합니다.");
        }

        // RefreshTokenProperties에 설정된 Refresh Token 기본 유효 기간(14일) 조회
        Duration refreshTokenExpiration = refreshTokenProperties.expiration();

        // 현재 Refresh Token 발급 시각에 기본 유효 기간(14일)을 더하여
        // 최대 세션 만료 시각을 고려하기 전의 기본 토큰 만료 시각 계산
        Instant defaultExpiresAt = issuedAt.plus(refreshTokenExpiration);

        // 기본 토큰 만료 시각이 최대 세션 만료 시각을 초과하는지 검증
        if (defaultExpiresAt.isAfter(sessionExpiresAt)) {

            // 최대 세션은 아직 유효하지만 기본 토큰 유효 기간(14일)을
            // 모두 부여하면 최대 세션 유지 기간을 초과하는 상황
            // 따라서 최대 세션 만료 시각을 실제 토큰 만료 시각으로 반환
            return sessionExpiresAt;

        } else {

            // 기본 토큰 만료 시각이 최대 세션 만료 시각보다 이전이거나 동일한 경우
            // 기본 유효 기간(14일)을 모두 부여할 수 있으므로 기본 만료 시각 반환
            return defaultExpiresAt;

        }

    }

}