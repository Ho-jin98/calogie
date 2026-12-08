package com.calogie.backend.security.handler;

import java.io.IOException;

import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import com.calogie.backend.global.exception.CommonErrorCode;
import com.calogie.backend.security.response.SecurityResponseWriter;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;

// 인증되지 않은 사용자의 보호된 리소스 접근 및 인증 실패를 처리하는 클래스
@Component
@RequiredArgsConstructor
public class CustomAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private final SecurityResponseWriter securityResponseWriter;

    // 인증 실패 시 공통 오류 응답 형식으로 401 응답 반환
    @Override
    public void commence(
            // 클라이언트가 전달한 HTTP 요청 정보
            HttpServletRequest request,
            // 클라이언트에게 반환할 HTTP 응답 정보
            HttpServletResponse response,
            // 발생한 인증 관련 예외 정보
            AuthenticationException authException) throws IOException, ServletException {

        securityResponseWriter.writeErrorResponse(response, CommonErrorCode.UNAUTHORIZED);
    }

}
