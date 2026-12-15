package com.calogie.backend.global.response;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.calogie.backend.domain.auth.code.AuthSuccessCode;
import com.calogie.backend.global.exception.CommonErrorCode;
import com.calogie.backend.global.exception.ErrorCode;

// 공통 API 응답 객체 생성 기능 검증
// 성공 및 실패 응답 규격과 Clock 기반 응답 생성 시각 확인
public class ApiResponseFactoryTest {

    // 응답 생성 시각의 초 미만 정밀도가 유지되는지 검증하기 위한 고정 시각
    private final Instant fixedTime = Instant.parse("2026-12-15T08:00:00.123456789Z");

    private final Clock fixedClock = Clock.fixed(fixedTime, ZoneOffset.UTC);

    // Spring Context 없이 고정 Clock을 생성자로 전달하여 Factory 생성
    private final ApiResponseFactory apiResponseFactory = new ApiResponseFactory(fixedClock);

    // 성공 응답 객체 생성 기능 검증
    // 응답 코드, 메시지, 데이터 및 생성 시각이 올바르게 설정되는지 확인
    @Test
    @DisplayName("성공 응답 객체가 공통 응답 규격에 맞게 생성되어야 한다.")
    void successResponse() {

        // given
        SuccessCode successCode = AuthSuccessCode.SIGNUP_SUCCESS;

        String data = "test-data";

        // when
        ApiResponse<String> response = apiResponseFactory.success(successCode, data);

        // then

        // 전달받은 성공 코드의 응답 코드와 기본 메시지가 적용되었는지 검증
        assertThat(response.getCode()).isEqualTo(successCode.getCode());
        assertThat(response.getMessage()).isEqualTo(successCode.getMessage());

        // 전달받은 응답 데이터가 그대로 반환되는지 검증
        assertThat(response.getData()).isEqualTo(data);

        // 주입받은 Clock의 시각과 응답 생성 시각이 정확히 일치하는지 검증
        // 초 미만의 시간 정밀도도 그대로 유지되는지 확인
        assertThat(response.getTimestamp()).isEqualTo(fixedTime);
    }

    // 기본 실패 응답 객체 생성 기능 검증
    // ErrorCode의 기본 메시지가 적용되고 data가 null인지 확인
    @Test
    @DisplayName("기본 실패 응답 객체가 공통 응답 규격에 맞게 생성되어야 한다.")
    void errorResponse() {

        // given
        ErrorCode errorCode = CommonErrorCode.INVALID_REQUEST;

        // when
        ApiResponse<Void> response = apiResponseFactory.error(errorCode);

        // then
        assertThat(response.getCode()).isEqualTo(errorCode.getCode());
        assertThat(response.getMessage()).isEqualTo(errorCode.getMessage());

        // 기본 실패 응답에는 별도의 응답 데이터가 포함되지 않음
        assertThat(response.getData()).isNull();

        assertThat(response.getTimestamp()).isEqualTo(fixedTime);
    }

    // 상세 메시지를 포함한 실패 응답 객체 생성 기능 검증
    // ErrorCode의 기본 메시지 대신 전달받은 상세 메시지가 적용되는지 확인
    @Test
    @DisplayName("실패 응답에 전달받은 상세 메시지가 적용되어야 한다.")
    void errorResponseWithMessage() {

        // given
        ErrorCode errorCode = CommonErrorCode.INVALID_REQUEST;

        String errorMessage = "상세 오류 메시지입니다.";

        // when
        ApiResponse<Void> response = apiResponseFactory.errorWithMessage(
                errorCode, errorMessage);

        // then
        assertThat(response.getCode()).isEqualTo(errorCode.getCode());

        // ErrorCode의 기본 메시지가 아닌 직접 전달한 메시지가 적용되었는지 검증
        assertThat(response.getMessage()).isEqualTo(errorMessage);

        assertThat(response.getData()).isNull();
        assertThat(response.getTimestamp()).isEqualTo(fixedTime);
    }

    // 상세 데이터를 포함한 실패 응답 객체 생성 기능 검증
    // ErrorCode의 기본 메시지와 전달받은 상세 데이터가 함께 반환되는지 확인
    @Test
    @DisplayName("실패 응답에 전달받은 상세 데이터가 포함되어야 한다.")
    void errorResponseWithData() {

        // given
        ErrorCode errorCode = CommonErrorCode.INVALID_REQUEST;

        String data = "test-error-data";

        // when
        ApiResponse<String> response = apiResponseFactory.error(errorCode, data);

        // then
        assertThat(response.getCode()).isEqualTo(errorCode.getCode());
        assertThat(response.getMessage()).isEqualTo(errorCode.getMessage());

        // 일반 실패 응답과 달리 전달받은 상세 데이터가 포함되었는지 검증
        assertThat(response.getData()).isEqualTo(data);

        assertThat(response.getTimestamp()).isEqualTo(fixedTime);
    }

}
