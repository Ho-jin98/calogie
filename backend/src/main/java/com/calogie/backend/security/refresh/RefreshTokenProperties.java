package com.calogie.backend.security.refresh;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;

// Refresh Token의 유효 기간 및 최대 세션 유지 기간에 대한 외부 설정값을 관리
// 애플리케이션 시작 시 설정값 및 설정값 간의 관계에 대한 유효성을 검증
@Validated
@ConfigurationProperties(prefix = "refresh-token")
public record RefreshTokenProperties(

        @NotNull(message = "Refresh Token 유효 기간은 필수 설정값입니다.") Duration expiration,

        @NotNull(message = "최대 세션 유지 기간은 필수 설정값입니다.") Duration maxSessionDuration) {

    // Refresh Token 유효 기간이 양수인지 검증
    // 0 또는 음수인 경우 유효하지 않은 설정값으로 판단
    @AssertTrue(message = "Refresh Token 유효 기간은 0보다 커야 합니다.")
    public boolean isExpirationValid() {

        // null 검증은 @NotNull에 위임하며,
        // 검증 과정에서 NullPointerException이 발생하지 않도록 방지
        if (expiration == null) {
            return true;
        }

        // isZero(): Duration이 나타내는 시간 길이가 0인지 확인
        // isNegative(): Duration이 나타내는 시간 길이가 음수인지 확인
        // 유효 기간이 0 또는 음수라면 false, 양수라면 true 반환
        if (expiration.isZero() || expiration.isNegative()) {
            return false;
        } else {
            return true;
        }
    }

    @AssertTrue(message = "최대 세션 유지 기간은 0보다 커야 합니다.")
    public boolean isMaxSessionDurationValid() {

        // null 검증은 @NotNull에 위임하며,
        // 검증 과정에서 NullPointerException이 발생하지 않도록 방지
        if (maxSessionDuration == null) {
            return true;
        }

        // 최대 세션 유지 기간이 0 또는 음수라면 false,
        // 양수라면 true 반환
        if (maxSessionDuration.isZero() || maxSessionDuration.isNegative()) {
            return false;
        } else {
            return true;
        }
    }

    // Refresh Token 유효 기간과 최대 세션 유지 기간의 관계를 검증
    // Refresh Token의 기본 유효 기간이 최대 세션 유지 기간을 초과하지 않도록 제한
    @AssertTrue(message = "Refresh Token 유효 기간은 최대 세션 유지 기간을 초과할 수 없습니다.")
    public boolean isSessionDurationValid() {

        // 두 설정값 중 하나라도 null인 경우 @NotNull에 검증을 위임
        // null인 객체를 비교하는 과정에서 발생할 수 있는 NullPointerException 방지
        if (expiration == null || maxSessionDuration == null) {
            return true;
        }

        // compareTo(): 두 Duration 객체가 나타내는 시간 길이를 비교
        // 호출 객체가 비교 대상보다 작으면 음수, 같으면 0, 크면 양수 반환
        int result = expiration.compareTo(maxSessionDuration);

        // Refresh Token 유효 기간이 최대 세션 유지 기간보다 길다면 false,
        // 작거나 같다면 true 반환
        if (result > 0) {
            return false;
        } else {
            return true;
        }
    }

    // Refresh Token 기본 유효 기간의 시간 정밀도 검증
    // 토큰 관련 시간 관리 정책과 일관성을 유지하기 위해 정수 초 단위의 유효 기간만 허용
    @AssertTrue(message = "Refresh Token 유효 기간은 정수 초 단위여야 합니다.")
    public boolean isExpirationPrecisionValid() {

        // 설정값 존재 여부는 @NotNull에서 검증하므로
        // null인 경우 정밀도 검증을 수행하지 않음
        if (expiration == null) {
            return true;
        }

        // Refresh Token 기본 유효 기간 중 초 미만 부분을 나노초 단위로 조회
        int nano = expiration.getNano();

        // 초 미만의 값이 존재하면 정수 초 단위가 아니므로 검증 실패
        if (nano != 0) {
            return false;
        } else {
            return true;
        }
    }

    // 최대 세션 유지 기간의 시간 정밀도 검증
    // 최대 세션 만료 시각을 초 단위로 유지하기 위해 정수 초 단위의 유지 기간만 허용
    @AssertTrue(message = "최대 세션 유지 기간은 정수 초 단위여야 합니다.")
    public boolean isMaxSessionDurationPrecisionValid() {

        // 설정값 존재 여부는 @NotNull에 검증 위임
        if (maxSessionDuration == null) {
            return true;
        }

        // 최대 세션 유지 기간 중 초 미만 부분을 나노초 단위로 조회
        int nano = maxSessionDuration.getNano();

        // 최대 세션 만료 시각에 초 미만의 값이 포함되지 않도록 정밀도 검증
        if (nano != 0) {
            return false;
        } else {
            return true;
        }
    }

}
