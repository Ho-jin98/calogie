package com.calogie.backend.global.exception;

import org.springframework.http.HttpStatusCode;

// 별도로 정의하지 않은 Spring MVC 예외의 오류 정보를 동적으로 구성하는 클래스
// Spring 예외에서 제공하는 HTTP 상태 코드를 유지하여
// 처리되지 않은 HTTP 관련 예외가 일괄적으로 500 응답으로 반환되는 문제를 방지
// HTTP 상태 코드, 에러 코드, 에러 메시지를 관리
// ErrorCode 인터페이스를 구현

public class SpringErrorCode implements ErrorCode {

    private final HttpStatusCode status;

    private final String code;

    private final String message;

    private SpringErrorCode(HttpStatusCode status, String code, String message) {
        this.status = status;
        this.code = code;
        this.message = message;
    }

    @Override
    public HttpStatusCode getStatus() {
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

    public static SpringErrorCode of(HttpStatusCode status, String code, String message) {
        return new SpringErrorCode(status, code, message);
    }

}
