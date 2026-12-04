package com.calogie.backend.global.exception;

import org.springframework.http.HttpStatusCode;

// 에러 코드가 제공해야 하는 공통 규격을 정의하는 인터페이스
// HTTP 상태 코드, 에러 코드, 에러 메시지에 대한 메서드를 정의
// 공통 및 도메인별 에러 코드 Enum과 SpringErrorCode 클래스에서 구현
// 예외 처리와 실패 응답 생성에 일관된 규격을 제공
// HttpStatusCode를 사용하여 사전에 정의된 HTTP 상태 코드뿐만 아니라
// Spring 예외에서 제공하는 HTTP 상태 코드도 활용할 수 있도록 구성

public interface ErrorCode {

    HttpStatusCode getStatus();

    String getCode();

    String getMessage();

}
