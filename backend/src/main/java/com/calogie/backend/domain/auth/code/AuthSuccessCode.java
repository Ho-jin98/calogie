package com.calogie.backend.domain.auth.code;

import org.springframework.http.HttpStatus;

import com.calogie.backend.global.response.SuccessCode;

// 인증 도메인에서 발생하는 성공 응답 코드를 관리하는 Enum
// 회원가입, 로그인, 토큰 재발급 등 인증 관련 기능의 성공 응답에 필요한
// HTTP 상태 코드, 응답 코드, 응답 메시지를 정의
// SuccessCode 인터페이스를 구현

public enum AuthSuccessCode implements SuccessCode {

    SIGNUP_SUCCESS(HttpStatus.CREATED, "SIGNUP_SUCCESS", "회원가입을 축하드립니다."),
    LOGIN_SUCCESS(HttpStatus.OK, "LOGIN_SUCCESS", "로그인되었습니다."),
    TOKEN_REFRESH_SUCCESS(HttpStatus.OK, "TOKEN_REFRESH_SUCCESS", "토큰이 재발급되었습니다."),
    CSRF_TOKEN_ISSUE_SUCCESS(HttpStatus.OK, "CSRF_TOKEN_ISSUE_SUCCESS", "CSRF Token이 발급되었습니다.");

    private final HttpStatus status;
    private final String code;
    private final String message;

    private AuthSuccessCode(HttpStatus status, String code, String message) {
        this.status = status;
        this.code = code;
        this.message = message;
    }

    @Override
    public HttpStatus getStatus() {
        return this.status;
    }

    @Override
    public String getCode() {
        return this.code;
    }

    @Override
    public String getMessage() {
        return this.message;
    }

}
