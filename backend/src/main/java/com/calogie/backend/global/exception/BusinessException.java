package com.calogie.backend.global.exception;

import lombok.Getter;

// 서비스에서 발생하는 비즈니스 예외의 공통 추상 클래스
// RuntimeException을 상속하며, ErrorCode를 통해 발생한 오류의
// HTTP 상태 코드, 에러 코드, 에러 메시지에 접근할 수 있도록 한다.
// 각 도메인의 예외 클래스가 상속, GlobalExceptionHandler에서 비즈니스 예외를 공통으로 처리

@Getter

public abstract class BusinessException extends RuntimeException {

    private final ErrorCode errorCode;

    protected BusinessException(ErrorCode errorCode) {
        super(errorCode.getMessage());
        this.errorCode = errorCode;
    }

}
