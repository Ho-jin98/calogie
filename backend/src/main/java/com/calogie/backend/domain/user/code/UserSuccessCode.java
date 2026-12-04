package com.calogie.backend.domain.user.code;

import org.springframework.http.HttpStatus;

import com.calogie.backend.global.response.SuccessCode;

// 사용자 도메인에서 발생하는 성공 응답 코드를 관리하는 Enum
// 사용자 정보 조회 및 수정 등 사용자 관련 기능의 성공 응답에 필요한
// HTTP 상태 코드, 응답 코드, 응답 메시지를 정의
// SuccessCode 인터페이스를 구현

public enum UserSuccessCode implements SuccessCode {

    USER_PROFILE_RETRIEVED(HttpStatus.OK, "USER_PROFILE_RETRIEVED", "내 정보가 조회되었습니다.");

    private final HttpStatus status;
    private final String code;
    private final String message;

    private UserSuccessCode(HttpStatus status, String code, String message) {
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
