package com.calogie.backend.security.jwt;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

// JWT 관련 외부 설정값을 관리하는 설정 객체
// 비밀키와 Access Token 유효 시간을 바인딩하여 제공
@Validated // 설정값에 대한 Bean Validation 수행
@ConfigurationProperties(prefix = "jwt") // jwt 접두사의 외부 설정값 바인딩
public record JwtProperties(

        @NotBlank(message = "JWT 비밀키는 필수 설정값입니다.")
        String secretKey,

        @NotNull(message = "Access Token 만료 시간은 필수 설정값입니다.")
        Duration accessTokenExpiration) {

    // Access Token 만료 시간이 양수인지 검증
    // 만료 시간이 0 또는 음수일 경우 유효성 검증 실패
    @AssertTrue(message = "Access Token 만료 시간은 0보다 커야 합니다.")
    public boolean isAccessTokenExpirationValid() {

        // Bean Validation은 각 검증 어노테이션의 실행 순서를 보장하지 않음
        // null 여부는 @NotNull에 위임하고 NullPointerException 방지를 위해 true 반환
        if (accessTokenExpiration == null) {
            return true;
        }

        // isNegative(): 음수 여부 확인
        // isZero(): 0 여부 확인
        // 만료 시간이 음수 또는 0이면 검증 실패, 양수이면 검증 성공
        if (accessTokenExpiration.isNegative() || accessTokenExpiration.isZero()) {
            return false;
        } else {
            return true;
        }
    }

    // Access Token 유효 기간의 시간 정밀도 검증
    // JWT 시간 관련 Claim과 일관성을 유지하기 위해 정수 초 단위의 유효 기간만 허용
    @AssertTrue(message = "Access Token 유효 기간은 정수 초 단위여야 합니다.")
    public boolean isAccessTokenExpirationPrecisionValid() {

        // 설정값 존재 여부는 @NotNull에서 검증하므로
        // null인 경우 정밀도 검증을 수행하지 않음
        if (accessTokenExpiration == null) {
            return true;
        }

        // Duration의 전체 시간 중 초 미만 부분을 나노초 단위로 조회
        // ex) 1500ms -> 1초 + 500000000ns
        int nano = accessTokenExpiration.getNano();

        // 초 미만의 값이 존재하면 정수 초 단위의 유효 기간이 아니므로 검증 실패
        if (nano != 0) {
            return false;
        } else {

            // 초 미만의 값이 존재하지 않으면 정밀도 검증 통과
            return true;
        }

    }
}
