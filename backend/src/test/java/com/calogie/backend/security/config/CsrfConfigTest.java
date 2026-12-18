package com.calogie.backend.security.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfToken;

import com.calogie.backend.security.cookie.CookieProperties;

import jakarta.servlet.http.Cookie;

// CSRF Token 저장소에 설정한 Cookie 보안 정책을 검증하는 테스트 클래스
// CSRF Cookie 발급 및 만료 시 설정한 Cookie 속성이 적용되는지 확인
public class CsrfConfigTest {

    // Secure 설정이 false인 환경에서 CSRF Cookie 발급 동작 검증
    // 설정값과 Cookie 보안 정책이 실제 HTTP 응답에 정상적으로 반영되는지 확인
    @Test
    @DisplayName("Cookie Secure 설정이 false라면 CSRF Cookie에도 반영되어야 한다.")
    void issueCsrfCookieWithSecureDisabled() {

        // given

        // Spring Context를 로딩하지 않고 CSRF 설정 클래스 직접 생성
        CsrfConfig csrfConfig = new CsrfConfig();

        // Secure 속성을 비활성화한 환경을 구성하기 위한 Cookie 설정 객체 생성
        CookieProperties cookieProperties = new CookieProperties(false);

        // 설정 클래스의 Bean 생성 메서드를 직접 호출하여 실제 CSRF Token 저장소 생성,
        // 전달한 CookieProperties를 기반으로 Cookie 보안 속성이 설정됨
        CookieCsrfTokenRepository repository = csrfConfig.csrfTokenRepository(cookieProperties);

        // 실제 HTTP 통신 없이 요청 및 응답을 구성하기 위한 테스트용 객체 생성,
        // repository가 HTTP 응답에 추가하는 Cookie를 검증하기 위해 사용
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        // when

        // generateToken(): 새로운 원본 CSRF Token 객체를 생성하는 메서드,
        // Token 객체만 생성하며 HTTP 응답에 Cookie를 추가하지는 않음
        CsrfToken csrfToken = repository.generateToken(request);

        // saveToken(): 전달받은 CSRF Token의 원본 값을 Cookie에 저장하는 메서드,
        // setCookieCustomizer()에서 설정한 Cookie 속성을 적용하여 HTTP 응답에 추가
        repository.saveToken(csrfToken, request, response);

        // then

        // getCookie(): HTTP 응답에서 지정한 이름의 Cookie 객체를 조회,
        // 해당 이름의 Cookie가 존재하지 않으면 null 반환
        Cookie csrfCookie = response.getCookie("XSRF-TOKEN");

        // CSRF Cookie가 정상적으로 발급되었는지 검증
        assertThat(csrfCookie).isNotNull();

        // CSRF Cookie의 이름과 저장된 값 검증,
        // getToken()을 통해 생성한 원본 CSRF Token 문자열과 Cookie의 값을 비교
        assertThat(csrfCookie.getName()).isEqualTo("XSRF-TOKEN");
        assertThat(csrfCookie.getValue()).isEqualTo(csrfToken.getToken());

        // JavaScript에서 Cookie에 직접 접근할 수 없도록 HttpOnly 속성이 활성화되었는지 검증
        assertThat(csrfCookie.isHttpOnly()).isEqualTo(true);

        // CookieProperties에 전달한 Secure 설정값이 false이므로,
        // HTTP 환경에서도 Cookie를 전송할 수 있도록 Secure 속성이 비활성화되었는지 검증
        assertThat(csrfCookie.getSecure()).isEqualTo(false);

        // Cross-Site 요청 시 Cookie 전송을 제한하기 위한 SameSite 정책 검증,
        // getAttribute(): 지정한 이름의 Cookie 속성값을 문자열로 조회
        assertThat(csrfCookie.getAttribute("SameSite")).isEqualTo("Lax");

        // 인증 관련 API 경로를 기준으로 Cookie의 전송 범위가 설정되었는지 검증
        assertThat(csrfCookie.getPath()).isEqualTo("/api/v1/auth");

        // Domain 속성을 명시하지 않는 Host-only Cookie 정책 검증
        assertThat(csrfCookie.getDomain()).isNull();

        // Servlet Cookie에서 Max-Age가 -1이면 별도의 유지 기간을 지정하지 않은 상태를 의미,
        // 브라우저의 Session Cookie로 발급되도록 설정되었는지 검증
        assertThat(csrfCookie.getMaxAge()).isEqualTo(-1);
    }

    // Secure 설정이 true인 환경에서 CSRF Cookie 만료 동작 검증
    // 기존 Cookie의 보안 속성과 전송 범위를 유지하면서 만료 처리되는지 확인
    @Test
    @DisplayName("CSRF Cookie 만료 시 기존 보안 속성이 유지되고 Max-Age가 0이어야 한다.")
    void expiresCsrfCookieWithSecureEnabled() {

        // given
        CsrfConfig csrfConfig = new CsrfConfig();

        CookieProperties cookieProperties = new CookieProperties(true);

        CookieCsrfTokenRepository repository = csrfConfig.csrfTokenRepository(cookieProperties);

        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        // when

        // saveToken()의 첫 번째 매개변수에 null을 전달하면,
        // 기존 CSRF Cookie를 삭제하기 위한 만료 Cookie가 HTTP 응답에 추가됨
        repository.saveToken(null, request, response);

        // then
        Cookie csrfCookie = response.getCookie("XSRF-TOKEN");

        // Cookie 삭제를 지시하는 만료 Cookie가 응답에 포함되었는지 검증
        assertThat(csrfCookie).isNotNull();
        assertThat(csrfCookie.getName()).isEqualTo("XSRF-TOKEN");

        // 만료 Cookie에는 원본 CSRF Token 대신 빈 문자열이 설정되는지 검증
        assertThat(csrfCookie.getValue()).isEqualTo("");

        // 만료 처리 시에도 설정한 Cookie 보안 속성이 유지되는지 검증
        assertThat(csrfCookie.isHttpOnly()).isEqualTo(true);
        assertThat(csrfCookie.getSecure()).isEqualTo(true);
        assertThat(csrfCookie.getAttribute("SameSite")).isEqualTo("Lax");

        // 기존 Cookie와 동일한 삭제 대상을 식별할 수 있도록
        // Path와 Host-only 정책이 유지되는지 검증
        assertThat(csrfCookie.getPath()).isEqualTo("/api/v1/auth");
        assertThat(csrfCookie.getDomain()).isNull();

        // Max-Age가 0이면 브라우저에 Cookie를 즉시 만료시키도록 지시,
        // 일반적인 Session Cookie 발급이 아닌 만료 처리가 수행되었는지 검증
        assertThat(csrfCookie.getMaxAge()).isEqualTo(0);
    }

    // Secure 설정이 false인 환경에서 CSRF Cookie 만료 동작 검증
    // Cookie 만료 시에도 외부에서 전달한 Secure 설정값이 반영되는지 확인
    @Test
    @DisplayName("Cookie Secure 설정이 false라면 CSRF Cookie 만료 시에도 반영되어야 한다.")
    void expiresCsrfCookieWithSecureDisabled() {

        // given
        CsrfConfig csrfConfig = new CsrfConfig();

        CookieProperties cookieProperties = new CookieProperties(false);

        CookieCsrfTokenRepository repository = csrfConfig.csrfTokenRepository(cookieProperties);

        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        // when
        repository.saveToken(null, request, response);

        // then
        Cookie csrfCookie = response.getCookie("XSRF-TOKEN");

        assertThat(csrfCookie).isNotNull();
        assertThat(csrfCookie.getName()).isEqualTo("XSRF-TOKEN");
        assertThat(csrfCookie.getValue()).isEqualTo("");
        assertThat(csrfCookie.isHttpOnly()).isEqualTo(true);

        // Cookie 만료 시에도 Secure 속성이 true로 고정되지 않고,
        // CookieProperties에 전달한 false 설정값이 정상적으로 반영되는지 검증
        assertThat(csrfCookie.getSecure()).isEqualTo(false);

        assertThat(csrfCookie.getAttribute("SameSite")).isEqualTo("Lax");
        assertThat(csrfCookie.getPath()).isEqualTo("/api/v1/auth");
        assertThat(csrfCookie.getDomain()).isNull();
        assertThat(csrfCookie.getMaxAge()).isEqualTo(0);
    }
}
