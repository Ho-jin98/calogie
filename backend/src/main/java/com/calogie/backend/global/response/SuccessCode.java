package com.calogie.backend.global.response;

import org.springframework.http.HttpStatus;

// 성공 응답 코드가 제공해야 하는 공통 규격을 정의하는 인터페이스
// HTTP 상태코드, 응답 코드, 응답 메시지에 대한 메서드를 정의
// 각 도메인의 성공 코드 Enum이 구현하며, ApiResponse는 이를 통해 일관된 성공 응답을 생성

public interface SuccessCode {
    
    HttpStatus getStatus();

    String getCode();

    String getMessage();

}
