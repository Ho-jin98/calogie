package com.calogie.backend.security.cookie;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseCookie;

// Refresh Token Cookie 생성 및 만료 처리에 대한 단위 테스트
// 공통 보안 속성, 환경별 Secure 설정, 남은 유효 기간 및 경계값 검증
public class RefreshTokenCookieProviderTest {

    // 고정된 UTC 시각을 사용하여 Cookie의 남은 유효 기간을
    // 실제 테스트 실행 시각과 관계없이 일관되게 검증
    private final Instant fixedTime = Instant.parse("2026-12-17T08:00:00Z");
    private final Clock fixedClock = Clock.fixed(fixedTime, ZoneOffset.UTC);

    // Secure가 활성화된 기본 Cookie 설정 구성
    private final CookieProperties cookieProperties = new CookieProperties(true);

    private final RefreshTokenCookieProvider cookieProvider =
            new RefreshTokenCookieProvider(cookieProperties, fixedClock);

    @Test
    @DisplayName("Refresh Token Cookie 생성 시 공통 보안 속성과 남은 유효 기간이 적용되어야 한다.")
    void createCookie() {

        // given
        String refreshToken = "testRefreshToken";

        // 고정된 현재 시각으로부터 10초 이후를 토큰 만료 시각으로 설정
        Instant expiresAt = fixedTime.plusSeconds(10);

        // when
        ResponseCookie responseCookie = cookieProvider.createCookie(refreshToken, expiresAt);

        // then
        // Cookie 이름과 전달한 Refresh Token 원문이 정상적으로 설정되었는지 검증
        assertThat(responseCookie.getName()).isEqualTo("refreshToken");
        assertThat(responseCookie.getValue()).isEqualTo(refreshToken);

        // JavaScript 직접 접근 제한 및 HTTPS 기반 Cookie 전송 정책 검증
        assertThat(responseCookie.isHttpOnly()).isEqualTo(true);
        assertThat(responseCookie.isSecure()).isEqualTo(true);

        // Cross-Site 요청 제한 및 인증 관련 API로의 Cookie 전송 범위 제한 검증
        assertThat(responseCookie.getSameSite()).isEqualTo("Lax");
        assertThat(responseCookie.getPath()).isEqualTo("/api/v1/auth");

        // Domain 속성을 지정하지 않는 Host-only Cookie 정책 검증
        assertThat(responseCookie.getDomain()).isNull();

        // getMaxAge()는 Duration을 반환하므로
        // 실제 남은 유효 기간인 10초를 Duration 객체로 비교
        assertThat(responseCookie.getMaxAge()).isEqualTo(Duration.ofSeconds(10));
    }

    @Test
    @DisplayName("Secure 설정값이 false이면 Refresh Token Cookie의 Secure가 비활성화되어야 한다.")
    void createCookieWithSecureDisabled() {

        // given
        // 로컬 개발 환경을 가정하여 Secure가 비활성화된 설정 구성
        CookieProperties insecureProperties = new CookieProperties(false);

        RefreshTokenCookieProvider insecureCookieProvider =
                new RefreshTokenCookieProvider(insecureProperties, fixedClock);

        String refreshToken = "testRefreshToken";
        Instant expiresAt = fixedTime.plusSeconds(10);

        // when
        ResponseCookie responseCookie =
                insecureCookieProvider.createCookie(refreshToken, expiresAt);

        // then
        // Secure 설정값만 비활성화되고 나머지 Cookie 정책은 유지되는지 검증
        assertThat(responseCookie.getName()).isEqualTo("refreshToken");
        assertThat(responseCookie.getValue()).isEqualTo(refreshToken);
        assertThat(responseCookie.isHttpOnly()).isEqualTo(true);
        assertThat(responseCookie.isSecure()).isEqualTo(false);
        assertThat(responseCookie.getSameSite()).isEqualTo("Lax");
        assertThat(responseCookie.getPath()).isEqualTo("/api/v1/auth");
        assertThat(responseCookie.getDomain()).isNull();
        assertThat(responseCookie.getMaxAge()).isEqualTo(Duration.ofSeconds(10));
    }

    @Test
    @DisplayName("남은 유효 기간에 초 미만의 값이 포함되면 해당 부분을 절삭해야 한다.")
    void createCookieWithFractionalRemainingTime() {

        // given
        String refreshToken = "testRefreshToken";

        // 실제 현재 시각에 초 미만의 값이 포함된 상황 구성
        Instant fractionalTime = fixedTime.plusMillis(300);
        Clock fractionalClock = Clock.fixed(fractionalTime, ZoneOffset.UTC);

        RefreshTokenCookieProvider fractionalCookieProvider =
                new RefreshTokenCookieProvider(cookieProperties, fractionalClock);

        // 토큰 만료 시각은 초 단위로 유지하며 실제 남은 유효 기간은 9.7초
        Instant expiresAt = fixedTime.plusSeconds(10);

        // when
        ResponseCookie responseCookie =
                fractionalCookieProvider.createCookie(refreshToken, expiresAt);

        // then
        // 현재 시각을 정규화하거나 남은 유효 기간을 올림하지 않고,
        // 초 미만 부분을 절삭하여 Max-Age가 9초로 설정되는지 검증
        assertThat(responseCookie.getMaxAge()).isEqualTo(Duration.ofSeconds(9));
    }

    @Test
    @DisplayName("남은 유효 기간이 정확히 1초이면 Cookie를 생성할 수 있어야 한다.")
    void createCookieWithOneSecondRemaining() {

        // given
        String refreshToken = "testRefreshToken";
        Instant expiresAt = fixedTime.plusSeconds(1);

        // when
        ResponseCookie responseCookie = cookieProvider.createCookie(refreshToken, expiresAt);

        // then
        // Cookie 생성이 허용되는 최소 유효 기간인 1초에 대한 경계값 검증
        assertThat(responseCookie.getMaxAge()).isEqualTo(Duration.ofSeconds(1));
    }

    @Test
    @DisplayName("남은 유효 기간이 1초 미만이면 Cookie 생성에 실패해야 한다.")
    void createCookieWithLessThanOneSecondRemaining() {

        // given
        String refreshToken = "testRefreshToken";

        // 현재 시각에 500ms를 추가하여 실제 남은 유효 기간이 0.5초인 상황 구성
        Instant fractionalTime = fixedTime.plusMillis(500);
        Clock fractionalClock = Clock.fixed(fractionalTime, ZoneOffset.UTC);

        RefreshTokenCookieProvider fractionalCookieProvider =
                new RefreshTokenCookieProvider(cookieProperties, fractionalClock);

        Instant expiresAt = fixedTime.plusSeconds(1);

        // when & then
        // 토큰은 아직 만료되지 않았지만 정수 초 단위의 남은 시간이 0이므로,
        // 정상 발급용 Cookie가 Max-Age=0으로 생성되지 않도록 예외 발생 검증
        assertThatThrownBy(() ->
                fractionalCookieProvider.createCookie(refreshToken, expiresAt))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Refresh Token Cookie의 남은 유효 기간은 1초 이상이어야 합니다.");
    }

    @Test
    @DisplayName("현재 시각과 토큰 만료 시각이 동일하면 Cookie 생성에 실패해야 한다.")
    void createCookieAtExpiration() {

        // given
        String refreshToken = "testRefreshToken";
        Instant expiresAt = fixedTime;

        // when & then
        // 현재 시각과 만료 시각이 동일하면 남은 유효 기간은 0초이므로
        // Cookie 생성을 거부하는 만료 경계값 검증
        assertThatThrownBy(() ->
                cookieProvider.createCookie(refreshToken, expiresAt))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Refresh Token Cookie의 남은 유효 기간은 1초 이상이어야 합니다.");
    }

    @Test
    @DisplayName("이미 만료된 Refresh Token은 Cookie 생성에 실패해야 한다.")
    void createCookieAfterExpiration() {

        // given
        String refreshToken = "testRefreshToken";
        Instant expiresAt = fixedTime.minusSeconds(1);

        // when & then
        // 남은 유효 기간이 음수인 경우 Cookie 생성을 거부하여
        // 의도하지 않은 Session Cookie 생성 방지 여부 검증
        assertThatThrownBy(() ->
                cookieProvider.createCookie(refreshToken, expiresAt))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Refresh Token Cookie의 남은 유효 기간은 1초 이상이어야 합니다.");
    }

    @Test
    @DisplayName("Refresh Token Cookie 만료 시 동일한 Cookie 정책과 Max-Age 0이 적용되어야 한다.")
    void expireCookie() {

        // when
        ResponseCookie responseCookie = cookieProvider.expireCookie();

        // then
        // 기존 Cookie를 정상적으로 만료시킬 수 있도록 동일한 식별 속성 및 보안 정책 검증
        assertThat(responseCookie.getName()).isEqualTo("refreshToken");
        assertThat(responseCookie.isHttpOnly()).isEqualTo(true);
        assertThat(responseCookie.isSecure()).isEqualTo(true);
        assertThat(responseCookie.getSameSite()).isEqualTo("Lax");
        assertThat(responseCookie.getPath()).isEqualTo("/api/v1/auth");
        assertThat(responseCookie.getDomain()).isNull();

        // 만료용 Cookie의 값은 빈 문자열이며,
        // 브라우저에 즉시 만료를 지시하기 위해 Max-Age가 0인지 검증
        assertThat(responseCookie.getValue()).isEmpty();
        assertThat(responseCookie.getMaxAge()).isEqualTo(Duration.ZERO);
    }

    @Test
    @DisplayName("Secure 설정값이 false이면 만료용 Cookie에도 동일하게 적용되어야 한다.")
    void expireCookieWithSecureDisabled() {

        // given
        CookieProperties insecureProperties = new CookieProperties(false);

        RefreshTokenCookieProvider insecureCookieProvider =
                new RefreshTokenCookieProvider(insecureProperties, fixedClock);

        // when
        ResponseCookie responseCookie = insecureCookieProvider.expireCookie();

        // then
        // 만료용 Cookie에도 환경별 Secure 설정과 공통 Cookie 정책이 적용되는지 검증
        assertThat(responseCookie.getName()).isEqualTo("refreshToken");
        assertThat(responseCookie.isHttpOnly()).isEqualTo(true);
        assertThat(responseCookie.isSecure()).isEqualTo(false);
        assertThat(responseCookie.getSameSite()).isEqualTo("Lax");
        assertThat(responseCookie.getPath()).isEqualTo("/api/v1/auth");
        assertThat(responseCookie.getDomain()).isNull();
        assertThat(responseCookie.getValue()).isEmpty();
        assertThat(responseCookie.getMaxAge()).isEqualTo(Duration.ZERO);
    }
}