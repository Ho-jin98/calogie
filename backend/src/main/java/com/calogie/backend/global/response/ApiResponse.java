package com.calogie.backend.global.response;

import java.time.Instant;

import lombok.Getter;

// API의 성공 및 실패 응답 데이터를 보관하는 클래스
// 공통 응답 규격을 정의하고 각 필드의 재할당을 제한
@Getter
public class ApiResponse<T> {

    private final String code;
    private final String message;
    private final T data;

    // UTC 기준의 응답 생성 시각
    private final Instant timestamp;

    // 전달받은 응답 데이터 및 생성 시각을 초기화
    // package-private으로 선언하여 동일 패키지에서만 객체 생성 가능
    ApiResponse(String code, String message, T data, Instant timestamp) {
        this.code = code;
        this.message = message;
        this.data = data;

        // ApiResponseFactory에서 Clock을 기반으로 생성한 시각을 전달받아 저장
        // 응답 객체 내부에서는 현재 시각을 직접 조회하지 않음
        this.timestamp = timestamp;
    }

}