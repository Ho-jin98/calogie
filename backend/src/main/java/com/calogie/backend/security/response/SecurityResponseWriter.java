package com.calogie.backend.security.response;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;

import com.calogie.backend.global.exception.ErrorCode;
import com.calogie.backend.global.response.ApiResponseFactory;

import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import tools.jackson.databind.json.JsonMapper;

// Security 필터 계층의 공통 오류 응답 생성 및 HTTP 응답 작성을 담당하는 클래스
@Component
@RequiredArgsConstructor
public class SecurityResponseWriter {

    // 공통 응답 객체의 JSON 직렬화에 사용
    private final JsonMapper jsonMapper;

    // 공통 오류 응답 객체 생성을 담당하는 Factory
    private final ApiResponseFactory apiResponseFactory;

    // 전달받은 오류 코드를 기반으로 HTTP 오류 응답 작성
    public void writeErrorResponse(
            HttpServletResponse response,
            ErrorCode errorCode) throws IOException {

        response.setStatus(errorCode.getStatus().value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());

        // Factory를 통해 응답 생성 시각이 포함된 오류 응답 객체 생성
        // 생성된 응답 객체를 JSON 문자열로 직렬화
        String json = jsonMapper.writeValueAsString(apiResponseFactory.error(errorCode));
        response.getWriter().write(json);
    }

}
