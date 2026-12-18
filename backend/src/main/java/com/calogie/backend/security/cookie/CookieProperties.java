package com.calogie.backend.security.cookie;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.NotNull;

// Refresh Token 및 CSRF Token Cookie의 환경별 보안 설정값을 관리
// 애플리케이션 시작 시 필수 설정값의 존재 여부를 검증
@Validated
@ConfigurationProperties(prefix = "cookie")
public record CookieProperties(

    @NotNull(message = "Cookie Secure 설정은 필수 설정값입니다.")
    Boolean secure
) {
}