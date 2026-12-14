package com.calogie.backend.global.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.ZoneId;
import java.time.ZoneOffset;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

// ClockConfig의 Bean 등록 및 시간대 설정 검증
// UTC 기준의 Clock이 정상적으로 제공되는지 확인
public class ClockConfigTest {

    // ClockConfig만 등록한 테스트용 Spring Context 구성
    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withUserConfiguration(ClockConfig.class);

    // ClockConfig의 Bean 등록 여부 검증
    // Spring Context에 Clock 타입의 Bean이 하나만 존재하는지 확인
    @Test
    @DisplayName("Clock은 Spring Bean으로 정상적으로 등록되어야 한다.")
    void clockBeanRegistration() {

        contextRunner.run(context -> {

            // Clock 타입의 Bean이 하나만 등록되어 있는지 검증
            assertThat(context).hasSingleBean(Clock.class);
        });

    }

    // Clock의 시간대 설정 검증
    // 등록된 Clock이 UTC 시간대를 사용하는지 확인
    @Test
    @DisplayName("등록된 Clock은 UTC 시간대를 사용해야 한다.")
    void clockUsesUtcZone() {

        contextRunner.run(context -> {

            // Spring Context에 등록된 Clock Bean 조회
            Clock clock = context.getBean(Clock.class);

            // Clock 객체에 설정된 시간대 조회
            ZoneId zone = clock.getZone();

            // 조회한 시간대가 UTC와 일치하는지 검증
            assertThat(zone).isEqualTo(ZoneOffset.UTC);
        });

    }

}