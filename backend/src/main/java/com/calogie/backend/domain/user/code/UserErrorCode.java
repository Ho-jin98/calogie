package com.calogie.backend.domain.user.code;

import org.springframework.http.HttpStatus;

import com.calogie.backend.global.exception.ErrorCode;

// 사용자 도메인에서 발생하는 에러 코드를 관리하는 Enum
// 사용자 조회 실패 등 사용자 관련 기능에서 발생할 수 있는
// 오류의 HTTP 상태 코드, 에러 코드, 에러 메시지를 정의
// ErrorCode 인터페이스를 구현

public enum UserErrorCode implements ErrorCode {

    USER_NOT_FOUND(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "사용자를 찾을 수 없습니다."),
    EMAIL_ALREADY_EXISTS(HttpStatus.CONFLICT, "EMAIL_ALREADY_EXISTS", "이미 사용 중인 이메일입니다."),
    NICKNAME_ALREADY_EXISTS(HttpStatus.CONFLICT, "NICKNAME_ALREADY_EXISTS", "이미 사용 중인 닉네임입니다.");

    private final HttpStatus status;
    private final String code;
    private final String message;

    private UserErrorCode(HttpStatus status, String code, String message) {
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
