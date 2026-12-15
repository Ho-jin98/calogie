package com.calogie.backend.config;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.auditing.DateTimeProvider;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

// JPA Auditing 활성화 및 시간 공급 방식 설정
// JVM의 기본 시간대에 의존하지 않고 UTC 기준으로 엔터티의 생성 및 수정 시각 관리
@Configuration
@EnableJpaAuditing(dateTimeProviderRef = "auditingDateTimeProvider")
public class JpaConfig {

    // JPA Auditing에서 사용할 DateTimeProvider Bean 등록
    // ClockConfig에 등록된 UTC 기반 Clock을 활용하여 현재 시각 제공
    @Bean
    public DateTimeProvider auditingDateTimeProvider(Clock clock) {

        // @Bean 메서드의 매개변수를 통해 Spring Container에 등록된 Clock Bean을 주입받음
        // 별도의 필드 선언이나 생성자 주입 없이 메서드 매개변수를 통한 의존성 주입 가능

        // DateTimeProvider는 JPA Auditing에 사용할 현재 시각을 공급하는 인터페이스
        // 단일 추상 메서드인 getNow()를 람다식으로 구현
        DateTimeProvider provider = () -> {

            // 람다식 내부에서 현재 시각을 조회함으로써 Bean 생성 시점에 시간이 고정되지 않고,
            // JPA Auditing이 getNow()를 호출할 때마다 실제 현재 시각을 조회
            LocalDateTime currentTime = LocalDateTime.now(clock);

            // getNow()의 반환 타입은 Optional<TemporalAccessor>
            // LocalDateTime은 TemporalAccessor를 구현하므로 Optional로 감싸 반환 가능
            return Optional.of(currentTime);
        };

        // 구현한 DateTimeProvider 객체를 Spring Bean으로 등록
        // @EnableJpaAuditing의 dateTimeProviderRef를 통해 해당 Bean을 시간 공급자로 사용
        return provider;
    }

}