package com.calogie.backend.security.time;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;

// 토큰 관련 현재 시각 조회 및 발급 기준 시각 정규화를 담당하는 클래스
// Access Token과 Refresh Token에 공통으로 적용되는 시간 관리 정책 제공
@Component
@RequiredArgsConstructor
public class TokenTimeProvider {

    // 실제 환경에서는 ClockConfig에 등록된 UTC 기준 시스템 Clock을 주입받고,
    // 테스트 환경에서는 고정된 Clock을 전달하여 시간에 의존하지 않는 테스트 수행
    private final Clock clock;

    // 토큰 및 세션 만료 여부를 검증하기 위한 실제 현재 시각 조회
    // 정확한 만료 여부 판단을 위해 초 미만의 값을 절삭하지 않은 Instant 반환
    public Instant getCurrentTime() {

        // 주입받은 Clock을 기준으로 현재 시각 조회
        // 초 단위로 절삭하면 실제 만료된 시각을 정확하게 판단하지 못할 수 있으므로
        // Clock이 제공하는 현재 시각의 정밀도를 그대로 유지
        Instant currentTime = Instant.now(clock);

        return currentTime;

    }

    // 전달받은 현재 시각을 Access Token과 Refresh Token의 공통 발급 기준 시각으로 변환
    // JWT의 iat, exp Claim과 시간 정밀도를 일치시키기 위해 초 단위로 정규화
    public Instant normalizeIssuedAt(Instant currentTime) {

        // JWT의 시간 관련 Claim은 초 단위로 기록되므로
        // 밀리초, 마이크로초, 나노초에 해당하는 초 미만의 값을 절삭
        // ex) 08:00:00.123456789 -> 08:00:00
        Instant normalizedTime = currentTime.truncatedTo(ChronoUnit.SECONDS);

        // 현재 시각을 다시 조회하지 않고 전달받은 시각을 정규화함으로써
        // 만료 여부 검증에 사용한 시각과 토큰 발급 기준 시각의 일관성 유지
        return normalizedTime;

    }

}
