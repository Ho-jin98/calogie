package com.calogie.backend.global.response;

import java.time.Clock;
import java.time.Instant;

import org.springframework.stereotype.Component;

import com.calogie.backend.global.exception.ErrorCode;

import lombok.RequiredArgsConstructor;

// API의 성공 및 실패 응답 객체 생성을 담당하는 클래스
// UTC 기반 Clock을 활용하여 응답 생성 시각과 공통 응답 데이터 구성
@Component
@RequiredArgsConstructor
public class ApiResponseFactory {

    // ClockConfig에서 등록한 UTC 기반 Clock Bean을 생성자로 주입받음
    private final Clock clock;

    // 성공 응답 생성, SuccessCode의 기본 메시지와 응답 데이터 반환
    public <T> ApiResponse<T> success(SuccessCode successCode, T data) {
        return create(successCode.getCode(), successCode.getMessage(), data);
    }

    // 기본 실패 응답 생성, ErrorCode의 기본 메시지를 사용하며 data는 null로 설정
    public ApiResponse<Void> error(ErrorCode errorCode) {
        return create(errorCode.getCode(), errorCode.getMessage(), null);
    }

    // 상세 메시지를 포함한 실패 응답 생성, 전달받은 메시지를 사용하며 data는 null로 설정
    public ApiResponse<Void> errorWithMessage(ErrorCode errorCode, String errorMessage) {
        return create(errorCode.getCode(), errorMessage, null);
    }

    // 상세 데이터를 포함한 실패 응답 생성
    // ErrorCode의 기본 메시지와 상세 오류 데이터를 반환
    // ex) 필드, 객체, 메서드 매개변수 등의 유효성 검증 실패 정보 목록
    public <T> ApiResponse<T> error(ErrorCode errorCode, T data) {
        return create(errorCode.getCode(), errorCode.getMessage(), data);
    }

    // 공통 응답 객체 생성, 시간 조회 및 객체 생성 로직을 공통화하여 응답 생성 정책을 한 곳에서 관리
    private <T> ApiResponse<T> create(String code, String message, T data) {

        // 응답 객체를 생성할 때마다 주입받은 Clock을 기반으로 현재 시각 조회
        // 토큰 관련 시각과 달리 별도의 정규화 없이 원본 시간 정밀도 유지
        Instant timestamp = Instant.now(clock);

        // 응답 데이터와 생성 시각을 전달하여 ApiResponse 객체 생성
        return new ApiResponse<>(code, message, data, timestamp);
    }

}