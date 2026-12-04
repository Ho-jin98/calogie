package com.calogie.backend.global.response;

import java.time.LocalDateTime;

import com.calogie.backend.global.exception.ErrorCode;

import lombok.Getter;

// API의 성공 및 실패 응답 형식을 통일하기 위한 공통 응답 클래스
// code, message, data, timestamp로 응답 본문을 구성,
// 제네릭을 활용하여 다양한 타입의 응답 데이터를 담는다.
@Getter
public class ApiResponse<T> {

    private final String code;
    private final String message;
    private final T data;
    private final LocalDateTime timestamp;

    private ApiResponse(String code, String message, T data) {
        this.code = code;
        this.message = message;
        this.data = data;
        this.timestamp = LocalDateTime.now();
    }

    // 성공 응답 생성 - SuccessCode의 기본 메시지와 응답 데이터 반환
    public static <T> ApiResponse<T> success(SuccessCode successCode, T data) {
        return new ApiResponse<>(successCode.getCode(), successCode.getMessage(), data);
    }

    // 기본 실패 응답 생성 - ErrorCode의 기본 메시지 반환, data는 null
    public static ApiResponse<Void> error(ErrorCode errorCode) {
        return new ApiResponse<>(errorCode.getCode(), errorCode.getMessage(), null);
    }

    // 상세 메시지를 포함한 실패 응답 생성 - 전달받은 메시지 반환, data는 null
    public static ApiResponse<Void> errorWithMessage(ErrorCode errorCode, String errorMessage) {
        return new ApiResponse<Void>(errorCode.getCode(), errorMessage, null);
    }

    // 상세 데이터를 포함한 실패 응답 생성
    // ErrorCode의 기본 메시지와 상세 오류 데이터를 반환
    // ex) 필드, 객체, 메서드 매개변수 등의 유효성 검증 실패 정보 목록
    public static <T> ApiResponse<T> error(ErrorCode errorCode, T data) {
        return new ApiResponse<>(errorCode.getCode(), errorCode.getMessage(), data);
    }
}
