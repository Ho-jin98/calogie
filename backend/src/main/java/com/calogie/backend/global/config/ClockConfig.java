package com.calogie.backend.global.config;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// 애플리케이션의 공통 시간 관리 설정
// UTC 기준의 현재 시각을 제공하는 Clock Bean 등록
@Configuration
public class ClockConfig {

    // UTC 기준의 시스템 Clock을 Spring Bean으로 등록
    // 필요한 클래스에서 주입받아 현재 시각 조회에 사용
    @Bean
    public Clock clock() {

        // UTC 시간대를 사용하는 시스템 Clock 생성
        Clock clock = Clock.systemUTC();

        return clock;
    }

}
