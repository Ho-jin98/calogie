package com.calogie.backend.domain.auth.exception;

import com.calogie.backend.domain.auth.code.AuthErrorCode;
import com.calogie.backend.global.exception.BusinessException;

// 인증 도메인에서 발생하는 비즈니스 예외를 처리하는 클래스
// AuthErrorCode를 전달받아 공통 비즈니스 예외 처리 구조를 활용
public class AuthException extends BusinessException {

    public AuthException(AuthErrorCode authErrorCode) {
        super(authErrorCode);
    }

}
