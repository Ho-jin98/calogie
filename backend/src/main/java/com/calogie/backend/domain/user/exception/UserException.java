package com.calogie.backend.domain.user.exception;

import com.calogie.backend.domain.user.code.UserErrorCode;
import com.calogie.backend.global.exception.BusinessException;

// 사용자 도메인의 비즈니스 오류를 표현하기 위한 전용 예외 클래스.
// BusinessException을 상속하며 UserErrorCode를 전달받는다.
// 사용자 도메인에서 발생한 비즈니스 예외를 구분할 수 있도록 하며,
// GlobalExceptionHandler에서 BusinessException으로 공통 처리된다.

public class UserException extends BusinessException {

    public UserException(UserErrorCode userErrorCode) {
        super(userErrorCode);
    }

}
