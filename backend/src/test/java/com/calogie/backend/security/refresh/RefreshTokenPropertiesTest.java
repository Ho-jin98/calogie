package com.calogie.backend.security.refresh;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.ConfigurationPropertiesBindException;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;

// Refresh Token 설정 객체의 외부 설정값 바인딩 및 유효성 검증 테스트
// 개별 설정값과 두 유효 기간의 관계에 따른 컨텍스트 시작 여부를 검증
public class RefreshTokenPropertiesTest {

    // Refresh Token 설정 클래스만 등록하여 테스트용 ApplicationContext 구성
    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withUserConfiguration(TestConfig.class);

    // 정상적인 Refresh Token 설정값에 대한 바인딩 검증
    // 컨텍스트 시작 성공 및 각 설정값의 일치 여부 확인
    @Test
    @DisplayName("정상적인 Refresh Token 설정값은 RefreshTokenProperties에 올바르게 바인딩되어야 한다.")
    void validProperties() {

        // given

        // withPropertyValues(): 테스트에 사용할 외부 설정값을 직접 전달
        // application.yml을 사용하지 않고 지정된 설정값을 기준으로 바인딩 검증
        contextRunner.withPropertyValues(
                "refresh-token.expiration=14d",
                "refresh-token.max-session-duration=30d")

                // when

                // run(): 지정된 설정값과 설정 클래스를 기반으로 ApplicationContext 실행
                // 실행된 컨텍스트를 람다식의 매개변수로 전달받아 검증 수행
                .run(context -> {

                    // then

                    // 설정값 바인딩 및 유효성 검증 과정에서 오류가 발생하지 않고,
                    // ApplicationContext가 정상적으로 시작되었는지 검증
                    assertThat(context).hasNotFailed();

                    // RefreshTokenProperties 타입의 Bean이
                    // ApplicationContext에 정확히 하나만 등록되었는지 검증
                    assertThat(context).hasSingleBean(RefreshTokenProperties.class);

                    // ApplicationContext에 등록된 RefreshTokenProperties Bean을 조회
                    // 실제 바인딩된 설정값을 확인하기 위해 사용
                    RefreshTokenProperties properties = context.getBean(RefreshTokenProperties.class);

                    // 바인딩된 설정값이 기대하는 Duration 값과 일치하는지 검증
                    // Duration.ofDays()를 이용해 지정된 일수에 해당하는 Duration 객체 생성
                    assertThat(properties.expiration()).isEqualTo(Duration.ofDays(14));
                    assertThat(properties.maxSessionDuration()).isEqualTo(Duration.ofDays(30));
                });
    }

    // 두 유효 기간이 동일한 경우의 경계값 검증
    // 최대 세션 유지 기간과 동일한 Refresh Token 유효 기간을 허용하는지 확인
    @Test
    @DisplayName("Refresh Token 유효 기간과 최대 세션 유지 기간이 동일하면 검증에 성공해야 한다.")
    void equalDurations() {

        // given
        contextRunner.withPropertyValues(
                "refresh-token.expiration=30d",
                "refresh-token.max-session-duration=30d")

                // when
                .run(context -> {

                    // then

                    // 컨텍스트 정상 시작 및 설정 객체 단일 등록 검증
                    assertThat(context).hasNotFailed();
                    assertThat(context).hasSingleBean(RefreshTokenProperties.class);

                    RefreshTokenProperties properties = context.getBean(RefreshTokenProperties.class);

                    // 두 설정값이 동일한 30일로 정상 바인딩되었는지 검증
                    assertThat(properties.expiration()).isEqualTo(Duration.ofDays(30));
                    assertThat(properties.maxSessionDuration()).isEqualTo(Duration.ofDays(30));
                });
    }

    // Refresh Token 유효 기간이 0인 경우의 유효성 검증
    // 잘못된 설정값으로 인해 컨텍스트 시작에 실패하는지 확인
    @Test
    @DisplayName("Refresh Token 유효 기간이 0이면 컨텍스트 시작에 실패해야 한다.")
    void zeroExpiration() {

        // given
        contextRunner.withPropertyValues(
                "refresh-token.expiration=0d",
                "refresh-token.max-session-duration=30d")

                // when
                .run(context -> {

                    // then

                    // 컨텍스트 시작 실패 여부 검증
                    assertThat(context).hasFailed();

                    // 컨텍스트 시작 실패의 원인 예외 조회
                    Throwable startupFailure = context.getStartupFailure();

                    // 설정값 바인딩 실패 예외 및 유효성 검증 메시지 확인
                    assertThat(startupFailure).isInstanceOf(ConfigurationPropertiesBindException.class);
                    assertThat(startupFailure).hasStackTraceContaining("Refresh Token 유효 기간은 0보다 커야 합니다.");
                });
    }

    // Refresh Token 유효 기간이 음수인 경우의 유효성 검증
    // 유효하지 않은 기간 설정으로 인해 컨텍스트 시작에 실패하는지 확인
    @Test
    @DisplayName("Refresh Token 유효 기간이 음수이면 컨텍스트 시작에 실패해야 한다.")
    void negativeExpiration() {

        // given
        contextRunner.withPropertyValues(
                "refresh-token.expiration=-14d",
                "refresh-token.max-session-duration=30d")

                // when
                .run(context -> {

                    // then
                    assertThat(context).hasFailed();

                    Throwable startupFailure = context.getStartupFailure();

                    // 바인딩 실패 예외 및 검증 메시지 확인
                    assertThat(startupFailure).isInstanceOf(ConfigurationPropertiesBindException.class);
                    assertThat(startupFailure).hasStackTraceContaining("Refresh Token 유효 기간은 0보다 커야 합니다.");
                });
    }

    // Refresh Token 유효 기간이 누락된 경우의 유효성 검증
    // @NotNull에 의해 필수 설정값 누락이 검출되는지 확인
    @Test
    @DisplayName("Refresh Token 유효 기간이 누락되면 컨텍스트 시작에 실패해야 한다.")
    void missingExpiration() {

        // given
        contextRunner.withPropertyValues(
                "refresh-token.max-session-duration=30d")

                // when
                .run(context -> {

                    // then
                    assertThat(context).hasFailed();

                    Throwable startupFailure = context.getStartupFailure();

                    // 필수 설정값 누락에 대한 검증 메시지 확인
                    assertThat(startupFailure).isInstanceOf(ConfigurationPropertiesBindException.class);
                    assertThat(startupFailure).hasStackTraceContaining("Refresh Token 유효 기간은 필수 설정값입니다.");
                });
    }

    // 최대 세션 유지 기간이 0인 경우의 유효성 검증
    // 유효하지 않은 기간 설정으로 인해 컨텍스트 시작에 실패하는지 확인
    @Test
    @DisplayName("최대 세션 유지 기간이 0이면 컨텍스트 시작에 실패해야 한다.")
    void zeroMaxSessionDuration() {

        // given
        contextRunner.withPropertyValues(
                "refresh-token.expiration=14d",
                "refresh-token.max-session-duration=0d")

                // when
                .run(context -> {

                    // then
                    assertThat(context).hasFailed();

                    Throwable startupFailure = context.getStartupFailure();

                    // 최대 세션 유지 기간에 대한 검증 메시지 확인
                    assertThat(startupFailure).isInstanceOf(ConfigurationPropertiesBindException.class);
                    assertThat(startupFailure).hasStackTraceContaining("최대 세션 유지 기간은 0보다 커야 합니다.");
                });
    }

    // 최대 세션 유지 기간이 음수인 경우의 유효성 검증
    // 유효하지 않은 기간 설정으로 인해 컨텍스트 시작에 실패하는지 확인
    @Test
    @DisplayName("최대 세션 유지 기간이 음수이면 컨텍스트 시작에 실패해야 한다.")
    void negativeMaxSessionDuration() {

        // given
        contextRunner.withPropertyValues(
                "refresh-token.expiration=14d",
                "refresh-token.max-session-duration=-30d")

                // when
                .run(context -> {

                    // then
                    assertThat(context).hasFailed();

                    Throwable startupFailure = context.getStartupFailure();

                    // 최대 세션 유지 기간에 대한 검증 메시지 확인
                    assertThat(startupFailure).isInstanceOf(ConfigurationPropertiesBindException.class);
                    assertThat(startupFailure).hasStackTraceContaining("최대 세션 유지 기간은 0보다 커야 합니다.");
                });
    }

    // 최대 세션 유지 기간이 누락된 경우의 유효성 검증
    // @NotNull에 의해 필수 설정값 누락이 검출되는지 확인
    @Test
    @DisplayName("최대 세션 유지 기간이 누락되면 컨텍스트 시작에 실패해야 한다.")
    void missingMaxSessionDuration() {

        // given
        contextRunner.withPropertyValues(
                "refresh-token.expiration=14d")

                // when
                .run(context -> {

                    // then
                    assertThat(context).hasFailed();

                    Throwable startupFailure = context.getStartupFailure();

                    // 필수 설정값 누락에 대한 검증 메시지 확인
                    assertThat(startupFailure).isInstanceOf(ConfigurationPropertiesBindException.class);
                    assertThat(startupFailure).hasStackTraceContaining("최대 세션 유지 기간은 필수 설정값입니다.");
                });
    }

    // Refresh Token 유효 기간이 최대 세션 유지 기간을 초과하는 경우 검증
    // 두 설정값 사이의 관계가 유효하지 않으면 컨텍스트 시작에 실패하는지 확인
    @Test
    @DisplayName("Refresh Token 유효 기간이 최대 세션 유지 기간을 초과하면 컨텍스트 시작에 실패해야 한다.")
    void expirationExceedsMaxSessionDuration() {

        // given
        contextRunner.withPropertyValues(
                "refresh-token.expiration=40d",
                "refresh-token.max-session-duration=30d")

                // when
                .run(context -> {

                    // then
                    assertThat(context).hasFailed();

                    Throwable startupFailure = context.getStartupFailure();

                    // 두 유효 기간의 관계에 대한 검증 메시지 확인
                    assertThat(startupFailure).isInstanceOf(ConfigurationPropertiesBindException.class);
                    assertThat(startupFailure).hasStackTraceContaining("Refresh Token 유효 기간은 최대 세션 유지 기간을 초과할 수 없습니다.");
                });
    }

    // 테스트에 필요한 RefreshTokenProperties만 등록하기 위한 설정 클래스
    // @EnableConfigurationProperties를 통해 설정값 바인딩 및 Bean 등록 활성화
    @Configuration(proxyBeanMethods = false)
    @EnableConfigurationProperties(RefreshTokenProperties.class)
    static class TestConfig {

    }

}
