package com.calogie.backend.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.data.auditing.DateTimeProvider;

// JPA Auditing에 사용할 시간 공급 기능 검증
// 전달받은 Clock을 기반으로 UTC 기준의 현재 시각과 초 미만 정밀도를 유지하는지 확인
public class JpaConfigTest {

    // 실제 시스템 시각에 의존하지 않도록 테스트에 사용할 시각을 고정
    // 초 미만의 정밀도가 유지되는지 검증하기 위해 나노초 값까지 포함
    private final Instant fixedTime = Instant.parse("2026-12-15T08:00:00.123456789Z");

    // Clock.fixed()를 통해 항상 동일한 시각을 반환하는 Clock 생성
    // UTC 시간대를 지정하여 실행 환경 및 JVM의 기본 시간대에 영향을 받지 않도록 구성
    private final Clock fixedClock = Clock.fixed(fixedTime, ZoneOffset.UTC);

    // Spring Context를 실행하지 않고 JpaConfig 객체를 직접 생성
    // DateTimeProvider의 시간 공급 로직만 독립적으로 검증하기 위한 단위 테스트
    private final JpaConfig jpaConfig = new JpaConfig();

    // UTC 기반 Auditing 시간 공급 기능 검증
    // 초 미만의 정밀도를 유지한 현재 시각이 반환되는지 확인
    @Test
    @DisplayName("DateTimeProvider는 UTC 기준의 현재 시각을 반환해야 한다.")
    void auditingDateTimeProvider() {

        // given

        // 고정 Clock을 기준으로 반환되어야 하는 기대 시각 설정
        // LocalDateTime은 시간대 정보를 포함하지 않으므로 UTC 기준의 날짜와 시간만 표현
        LocalDateTime expectedTime = LocalDateTime.parse("2026-12-15T08:00:00.123456789");

        // when

        // 고정 Clock을 전달하여 테스트용 DateTimeProvider 객체 생성
        DateTimeProvider provider = jpaConfig.auditingDateTimeProvider(fixedClock);

        // then

        // getNow()를 호출하여 DateTimeProvider가 공급하는 현재 시각 조회
        // contains()를 통해 Optional 내부에 기대 시각이 존재하는지 검증하고,
        // UTC 기준 시각과 나노초 정밀도가 그대로 유지되는지 확인
        assertThat(provider.getNow()).contains(expectedTime);
    }

}