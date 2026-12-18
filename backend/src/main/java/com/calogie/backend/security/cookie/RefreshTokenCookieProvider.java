package com.calogie.backend.security.cookie;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;

// Refresh Token Cookie의 생성 및 만료 처리를 담당
// 공통 Cookie 보안 속성과 실제 남은 토큰 유효 기간을 적용
@Component
@RequiredArgsConstructor
public class RefreshTokenCookieProvider {

    // Refresh Token Cookie 생성 및 만료 시 공통으로 적용할 정책
    private static final String COOKIE_NAME = "refreshToken";
    private static final String PATH = "/api/v1/auth";
    private static final String SAME_SITE = "Lax";

    private final CookieProperties cookieProperties;
    private final Clock clock;

    // Refresh Token의 실제 남은 유효 기간을 계산하여 Cookie 생성
    // 남은 유효 기간이 1초 미만인 경우 Cookie 생성 제한
    public ResponseCookie createCookie(String refreshToken, Instant expiresAt) {

        // Cookie 생성 시점의 실제 현재 시각 조회,
        // 남은 유효 기간을 정확하게 계산하기 위해 초 단위 정규화를 수행하지 않음
        Instant now = Instant.now(clock);

        // 현재 시각부터 Refresh Token 만료 시각까지 남은 시간 계산
        // between(시작 시각, 종료 시각): 두 시각 사이의 시간 차이를 Duration으로 반환
        Duration remainingDuration = Duration.between(now, expiresAt);

        // 남은 유효 기간의 정수 초 단위 값 조회,
        // 양수인 경우 초 미만 부분을 제외하여 Max-Age 계산
        long remainingSeconds = remainingDuration.getSeconds();

        // 이미 만료되었거나 남은 유효 기간이 1초 미만인 경우 Cookie 생성 거부,
        // Max-Age가 0이면 Cookie가 만료되고, 음수이면 Session Cookie로 처리될 수 있음
        if (remainingSeconds <= 0) {
            throw new IllegalArgumentException(
                    "Refresh Token Cookie의 남은 유효 기간은 1초 이상이어야 합니다.");
        }

        // Refresh Token 원문을 Cookie 값으로 설정하고 공통 보안 정책 적용,
        // 실제 남은 유효 기간을 Max-Age로 지정한 ResponseCookie 객체 생성 및 반환
        return buildCookie(refreshToken, remainingSeconds);
    }

    // 기존 Refresh Token Cookie를 만료시키기 위한 Cookie 객체 생성
    // 동일한 Cookie 식별 속성을 유지하고 Max-Age를 0으로 설정
    public ResponseCookie expireCookie() {

        return buildCookie("", 0);
    }

    // 전달받은 Cookie 값과 Max-Age를 기반으로 ResponseCookie 객체 생성
    // Cookie 생성 및 만료 시 동일한 보안 속성과 식별 정책을 적용
    private ResponseCookie buildCookie(String value, long maxAgeSeconds) {

        // 공통 Cookie 속성을 일관되게 적용하여 생성 및 만료 처리 간의
        // Cookie 이름, Path 및 보안 속성 불일치 방지
        return ResponseCookie.from(COOKIE_NAME, value)
                .httpOnly(true)
                .secure(cookieProperties.secure())
                .sameSite(SAME_SITE)
                .path(PATH)
                .maxAge(maxAgeSeconds)
                .build();

    }

}