package com.calogie.backend.domain.auth.code;

import org.springframework.http.HttpStatus;

import com.calogie.backend.global.exception.ErrorCode;

// 인증 도메인에서 발생하는 비즈니스 오류 정보를 관리하는 Enum
// 각 오류에 대한 HTTP 상태 코드, 에러 코드 및 메시지를 정의
public enum AuthErrorCode implements ErrorCode {

    INVALID_CREDENTIALS(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "이메일 또는 비밀번호를 다시 확인해주세요.");

    private final HttpStatus status;
    private final String code;
    private final String message;

    private AuthErrorCode(HttpStatus status, String code, String message) {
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
