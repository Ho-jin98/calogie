package com.calogie.backend.security.cookie;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.ConfigurationPropertiesBindException;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;

// Cookie 외부 설정값의 바인딩 및 유효성 검증 테스트
// Secure 설정값의 활성화, 비활성화, 누락 및 타입 변환 실패 검증
public class CookiePropertiesTest {

    // 전체 애플리케이션을 실행하지 않고 Cookie 설정 클래스만 등록
    // 설정값 바인딩 및 유효성 검증을 독립적으로 수행하기 위한 테스트용 ApplicationContext 구성
    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withUserConfiguration(TestConfig.class);

    @Test
    @DisplayName("Secure 설정값이 true이면 정상적으로 바인딩되어야 한다.")
    void secureEnabled() {

        // given
        // 테스트용 외부 설정값을 직접 전달하여 application.yml에 의존하지 않고 검증
        contextRunner.withPropertyValues(
                "cookie.secure=true")

                // when
                // 전달한 설정값을 기반으로 테스트용 ApplicationContext 실행
                .run(context -> {

                    // then
                    // 설정값 바인딩 및 유효성 검증 과정에서 예외가 발생하지 않고,
                    // ApplicationContext가 정상적으로 시작되었는지 검증
                    assertThat(context).hasNotFailed();

                    // CookieProperties 타입의 Bean이 정확히 하나 등록되었는지 검증
                    assertThat(context).hasSingleBean(CookieProperties.class);

                    // ApplicationContext에 등록된 CookieProperties Bean 조회
                    CookieProperties properties = context.getBean(CookieProperties.class);

                    // 외부 설정값 true가 CookieProperties의 secure 필드에
                    // 정상적으로 바인딩되었는지 검증
                    assertThat(properties.secure()).isEqualTo(true);
                });
    }

    @Test
    @DisplayName("Secure 설정값이 false이면 정상적으로 바인딩되어야 한다.")
    void secureDisabled() {

        // given
        contextRunner.withPropertyValues(
                "cookie.secure=false")

                // when
                .run(context -> {

                    // then
                    assertThat(context).hasNotFailed();
                    assertThat(context).hasSingleBean(CookieProperties.class);

                    CookieProperties properties = context.getBean(CookieProperties.class);

                    // 로컬 개발 환경에서는 Secure를 비활성화할 수 있어야 하므로,
                    // 명시적으로 전달한 false가 유효한 설정값으로 바인딩되는지 검증
                    assertThat(properties.secure()).isEqualTo(false);
                });
    }

    @Test
    @DisplayName("Secure 설정값이 누락되면 컨텍스트 시작에 실패해야 한다.")
    void missingSecure() {

        // given & when
        // cookie.secure 설정값을 전달하지 않은 상태에서 ApplicationContext 실행
        contextRunner.run(context -> {

            // then
            assertThat(context).hasFailed();

            // ApplicationContext 시작 과정에서 발생한 예외 객체 조회
            Throwable startupFailure = context.getStartupFailure();

            // secure 필드는 참조형인 Boolean이므로 설정값 누락 시 null이 되며,
            // @NotNull 유효성 검증 실패로 인해 설정값 바인딩에 실패했는지 검증
            assertThat(startupFailure).isInstanceOf(ConfigurationPropertiesBindException.class);

            // 단순히 바인딩 실패 여부만 확인하는 것이 아니라,
            // Secure 설정값 누락에 대한 @NotNull 검증 메시지가 포함되어 있는지 확인
            assertThat(startupFailure).hasStackTraceContaining("Cookie Secure 설정은 필수 설정값입니다.");
        });
    }

    @Test
    @DisplayName("Secure 설정값을 Boolean으로 변환할 수 없으면 바인딩에 실패해야 한다.")
    void invalidSecure() {

        // given
        // Boolean으로 변환할 수 없는 문자열을 외부 설정값으로 전달
        contextRunner.withPropertyValues(
                "cookie.secure=invalid")

                // when
                .run(context -> {

                    // then
                    assertThat(context).hasFailed();

                    Throwable startupFailure = context.getStartupFailure();

                    // 외부 설정값을 CookieProperties의 필드 타입으로 변환하지 못하여
                    // 설정값 바인딩 과정에서 예외가 발생했는지 검증
                    assertThat(startupFailure).isInstanceOf(ConfigurationPropertiesBindException.class);

                    // Spring Boot의 바인딩 예외는 실제 실패 원인이 되는 예외를 내부에 포함할 수 있음,
                    // hasRootCauseInstanceOf()는 예외의 cause를 따라 가장 근본적인 원인 예외의 타입을 검증
                    // Boolean으로 변환할 수 없는 값이 전달되어 IllegalArgumentException이 발생했는지 확인
                    assertThat(startupFailure).hasRootCauseInstanceOf(IllegalArgumentException.class);
                });
    }

    // CookieProperties를 설정값 바인딩 대상으로 등록하는 테스트 전용 설정 클래스
    // @Bean 메서드 간 호출을 사용하지 않으므로 proxyBeanMethods를 false로 설정
    @Configuration(proxyBeanMethods = false)
    @EnableConfigurationProperties(CookieProperties.class)
    static class TestConfig {

    }
}