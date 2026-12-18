package com.calogie.backend.security.handler;

import java.io.IOException;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.csrf.CsrfException;
import org.springframework.stereotype.Component;

import com.calogie.backend.global.exception.CommonErrorCode;
import com.calogie.backend.security.response.SecurityResponseWriter;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;

// 접근 권한 부족 및 CSRF 검증 실패 등의 접근 거부를 처리하는 클래스
// 접근 거부 원인에 따라 서로 다른 공통 오류 응답 반환
@Component
@RequiredArgsConstructor
public class CustomAccessDeniedHandler implements AccessDeniedHandler {

    private final SecurityResponseWriter securityResponseWriter;

    // 접근 거부 예외의 타입을 확인하여 오류 코드 구분
    // CSRF 검증 실패와 일반적인 접근 권한 부족에 대해 각각 403 응답 반환
    @Override
    public void handle(
            HttpServletRequest request,
            HttpServletResponse response,
            AccessDeniedException accessDeniedException) throws IOException, ServletException {

        // instanceof를 활용하여 전달받은 예외가 CsrfException 또는
        // 해당 클래스의 하위 타입(MissingCsrfTokenException, InvalidCsrfTokenException)인지 확인
        if (accessDeniedException instanceof CsrfException) {

            // CSRF 검증 실패를 일반적인 접근 권한 부족과 구분하여 반환,
            // 클라이언트에서 CSRF Token 재확보 등의 별도 대응이 가능하도록 처리
            securityResponseWriter.writeErrorResponse(response, CommonErrorCode.INVALID_CSRF_TOKEN);
        } else {

            // CSRF 관련 예외가 아닌 일반적인 접근 거부는 기존 FORBIDDEN 응답 유지
            securityResponseWriter.writeErrorResponse(response, CommonErrorCode.FORBIDDEN);
        }
    }

}
