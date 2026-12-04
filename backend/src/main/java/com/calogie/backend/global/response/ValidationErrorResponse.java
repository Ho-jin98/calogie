package com.calogie.backend.global.response;

import lombok.Getter;

// 유효성 검증 실패 정보를 담는 응답 DTO
// 필드 수준, 객체 수준, 메서드 매개변수 및 교차 매개변수의
// 검증 실패 정보를 표현
// 검증 대상의 필드명 또는 매개변수명과 실패 메시지를 저장
// 특정 필드나 매개변수에 종속되지 않는 오류 또는
// 매개변수명을 확인할 수 없는 경우 field를 null로 설정
// GlobalExceptionHandler에서 검증 오류를 해당 DTO로 변환하고,
// 여러 검증 오류를 목록으로 구성하여 클라이언트에게 전달

@Getter 
public class ValidationErrorResponse {

    private final String field;
    private final String message;

    private ValidationErrorResponse(String field, String message) {
        this.field = field;
        this.message = message;
    }

    public static ValidationErrorResponse of(String field, String message) {
        return new ValidationErrorResponse(field, message);
    }

}
