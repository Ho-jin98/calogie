package com.calogie.backend.security.handler;

import java.io.IOException;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import com.calogie.backend.global.exception.CommonErrorCode;
import com.calogie.backend.security.response.SecurityResponseWriter;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;

// 접근 권한 부족 및 CSRF 검증 실패 등의 접근 거부를 처리하는 클래스
@Component
@RequiredArgsConstructor
public class CustomAccessDeniedHandler implements AccessDeniedHandler {

    private final SecurityResponseWriter securityResponseWriter;

    // 접근 거부 시 공통 오류 응답 형식으로 403 응답 반환
    @Override
    public void handle(
            HttpServletRequest request,
            HttpServletResponse response,
            AccessDeniedException accessDeniedException) throws IOException, ServletException {

        securityResponseWriter.writeErrorResponse(response, CommonErrorCode.FORBIDDEN);
    }

}
