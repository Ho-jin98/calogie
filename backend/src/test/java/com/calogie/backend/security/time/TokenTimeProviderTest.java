package com.calogie.backend.security.time;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

// 토큰 관련 현재 시각 조회 및 발급 기준 시각 정규화 기능 검증
// 고정된 Clock을 사용하여 시간 정밀도 유지 및 초 단위 절삭 여부 확인
public class TokenTimeProviderTest {

    // 테스트에 사용할 현재 시각 고정
    private final Instant fixedTime = Instant.parse("2026-12-14T08:00:00.123456789Z");

    // 항상 동일한 시각을 반환하는 테스트용 Clock 생성
    private final Clock fixedClock = Clock.fixed(fixedTime, ZoneOffset.UTC);

    // 생성자를 통해 테스트용 Clock을 전달하여 Provider 생성
    private final TokenTimeProvider tokenTimeProvider = new TokenTimeProvider(fixedClock);

    // Clock 기반 현재 시각 조회 기능 검증
    // 주입받은 Clock의 시각을 정밀도 손실 없이 반환하는지 확인
    @Test
    @DisplayName("주입받은 Clock의 현재 시각이 정밀도 손실 없이 반환되어야 한다.")
    void getCurrentTime() {

        // when

        // 고정된 Clock이 주입된 TokenTimeProvider에서 현재 시각 조회
        Instant actualCurrentTime = tokenTimeProvider.getCurrentTime();

        // then

        // 초 미만의 값이 절삭되지 않고 기존 시각의 정밀도가 유지되는지 검증
        assertThat(actualCurrentTime).isEqualTo(fixedTime);
    }

    // 토큰 발급 기준 시각의 초 단위 정규화 기능 검증
    // 전달받은 시각에서 초 미만의 값이 정상적으로 절삭되는지 확인
    @Test
    @DisplayName("토큰 발급 기준 시각은 초 단위로 정규화되어야 한다.")
    void normalizeIssuedAt() {

        // given

        // 초 미만의 값이 제거된 기대 발급 시각 설정
        Instant expectedIssuedAt = Instant.parse("2026-12-14T08:00:00Z");

        // when

        // 초 미만의 값이 포함된 fixedTime을 전달하여 발급 기준 시각 정규화
        Instant actualIssuedAt = tokenTimeProvider.normalizeIssuedAt(fixedTime);

        // then

        // 초 미만의 값이 정상적으로 절삭되었는지 검증
        assertThat(actualIssuedAt).isEqualTo(expectedIssuedAt);

    }

    // 이미 초 단위로 정규화된 시각에 대한 경계값 검증
    // 추가 정규화를 수행하더라도 기존 시각의 값이 유지되는지 확인
    @Test
    @DisplayName("이미 초 단위로 정규화된 발급 시각은 변경되지 않아야 한다.")
    void normalizeAlreadyTruncatedIssuedAt() {

        // given

        // 초 미만의 값이 존재하지 않는 발급 시각 설정
        Instant issuedAt = Instant.parse("2026-12-14T08:00:00Z");

        // when
        Instant actualIssuedAt = tokenTimeProvider.normalizeIssuedAt(issuedAt);

        // then

        // 이미 정규화된 시각에 다시 정규화를 적용해도 기존 값이 유지되는지 검증
        assertThat(actualIssuedAt).isEqualTo(issuedAt);

    }

}
