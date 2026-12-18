package com.calogie.backend.security.handler;

import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.DefaultCsrfToken;
import org.springframework.security.web.csrf.InvalidCsrfTokenException;
import org.springframework.security.web.csrf.MissingCsrfTokenException;

import com.calogie.backend.global.exception.CommonErrorCode;
import com.calogie.backend.security.response.SecurityResponseWriter;

// 인증 및 인가 실패 Handler의 오류 처리 동작을 검증하는 단위 테스트 클래스
// SecurityResponseWriter에 올바른 응답 객체와 오류 코드가 전달되는지 검증
@ExtendWith(MockitoExtension.class)
public class SecurityHandlerTest {

    @Mock
    private SecurityResponseWriter securityResponseWriter;

    @InjectMocks
    private CustomAuthenticationEntryPoint customAuthenticationEntryPoint;

    @InjectMocks
    private CustomAccessDeniedHandler customAccessDeniedHandler;

    // 미인증 요청에 대한 AuthenticationEntryPoint의 오류 처리 동작 검증
    // SecurityResponseWriter에 UNAUTHORIZED 오류 코드가 전달되는지 확인
    @Test
    @DisplayName("인증 실패 시 SecurityResponseWriter에 UNAUTHORIZED 오류 코드를 전달한다.")
    void commenceUnauthorized() throws Exception {

        // given
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();
        BadCredentialsException badCredentialsException = new BadCredentialsException("인증 실패");

        // when
        customAuthenticationEntryPoint.commence(request, response, badCredentialsException);

        // then
        verify(securityResponseWriter, times(1)).writeErrorResponse(response, CommonErrorCode.UNAUTHORIZED);
    }

    // 접근 권한이 없는 요청에 대한 AccessDeniedHandler의 오류 처리 동작 검증
    // SecurityResponseWriter에 FORBIDDEN 오류 코드가 전달되는지 확인
    @Test
    @DisplayName("인가 실패시 SecurityResponseWriter에 FORBIDDEN 오류 코드를 전달한다.")
    void handleForbidden() throws Exception {

        // given
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();
        AccessDeniedException accessDeniedException = new AccessDeniedException("접근 권한 없음");

        // when
        customAccessDeniedHandler.handle(request, response, accessDeniedException);

        // then
        verify(securityResponseWriter, times(1)).writeErrorResponse(response, CommonErrorCode.FORBIDDEN);
    }

    // CSRF Token 누락에 대한 접근 거부 처리 검증
    // 일반 FORBIDDEN이 아닌 CSRF 전용 오류 코드가 전달되는지 확인
    @Test
    @DisplayName("CSRF Token 누락 시 SecurityResponseWriter에 INVALID_CSRF_TOKEN 오류 코드를 전달한다.")
    void handleMissingCsrfToken() throws Exception {

        // given
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        // CSRF 검증에 필요한 Token이 누락된 상황을 가정하여 예외 객체 생성
        MissingCsrfTokenException missingCsrfTokenException = new MissingCsrfTokenException(null);

        // when
        customAccessDeniedHandler.handle(request, response, missingCsrfTokenException);

        // then
        verify(securityResponseWriter, times(1))
                .writeErrorResponse(response, CommonErrorCode.INVALID_CSRF_TOKEN);
    }

    // CSRF Token 검증 실패에 대한 접근 거부 처리 검증
    // InvalidCsrfTokenException도 CSRF 전용 오류 코드로 처리되는지 확인
    @Test
    @DisplayName("CSRF Token 불일치 시 SecurityResponseWriter에 INVALID_CSRF_TOKEN 오류 코드를 전달한다.")
    void handleInvalidCsrfToken() throws Exception {

        // given
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        // 서버의 CSRF 검증 기준 Token 생성
        CsrfToken expectedToken = new DefaultCsrfToken(
                "X-XSRF-TOKEN",
                "_csrf",
                "expectedToken");

        // 검증 기준 Token과 클라이언트가 전달한 Token이 불일치하는 상황을 가정
        InvalidCsrfTokenException invalidCsrfTokenException = new InvalidCsrfTokenException(expectedToken,
                "invalidToken");

        // when
        customAccessDeniedHandler.handle(request, response, invalidCsrfTokenException);

        // then
        verify(securityResponseWriter, times(1))
                .writeErrorResponse(response, CommonErrorCode.INVALID_CSRF_TOKEN);
    }

}
