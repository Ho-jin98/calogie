package com.calogie.backend.security.jwt;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.ConfigurationPropertiesBindException;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;

// JWT 설정 객체의 외부 설정값 바인딩 및 유효성 검증 테스트
// 정상 설정의 Bean 등록과 잘못된 설정의 컨텍스트 시작 실패 여부를 검증
public class JwtPropertiesTest {

    // JWT 설정 클래스만 등록하여 테스트용 ApplicationContext 구성
    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withUserConfiguration(TestConfig.class);

    // 정상적인 JWT 설정값에 대한 바인딩 검증
    // 컨텍스트 시작 성공 및 JwtProperties의 각 설정값 일치 여부 확인
    @Test
    @DisplayName("정상적인 JWT 설정값은 JwtProperties에 올바르게 바인딩되어야 한다.")
    void validProperties() {

        // given
        contextRunner.withPropertyValues(
                "jwt.secret-key=test-secret-key",
                "jwt.access-token-expiration=30m")

                // when
                .run(context -> {

                    // then

                    // ApplicationContext 정상 시작 및 JwtProperties Bean 단일 등록 검증
                    assertThat(context).hasNotFailed();
                    assertThat(context).hasSingleBean(JwtProperties.class);

                    // 등록된 JwtProperties Bean을 조회하여 실제 바인딩된 설정값 검증
                    JwtProperties properties = context.getBean(JwtProperties.class);
                    assertThat(properties.secretKey()).isEqualTo("test-secret-key");
                    assertThat(properties.accessTokenExpiration()).isEqualTo(Duration.ofMinutes(30));
                });
    }

    // Access Token 만료 시간이 0인 경우 유효성 검증
    // 컨텍스트 시작 실패 및 설정값 검증 오류 발생 여부 확인
    @Test
    @DisplayName("Access Token 만료 시간이 0이면 컨텍스트 시작에 실패해야 한다.")
    void zeroAccessTokenExpiration() {

        // given
        contextRunner.withPropertyValues(
                "jwt.secret-key=test-secretKey",
                "jwt.access-token-expiration=0m")

                // when
                .run(context -> {

                    // then

                    // ApplicationContext 시작 실패 여부 검증
                    assertThat(context).hasFailed();

                    // 컨텍스트 시작 실패의 원인이 된 예외 객체 조회
                    Throwable startupFailure = context.getStartupFailure();

                    // 발생한 예외의 타입 및 스택 트레이스에 포함된 검증 메시지 확인
                    assertThat(startupFailure).isInstanceOf(ConfigurationPropertiesBindException.class);
                    assertThat(startupFailure).hasStackTraceContaining("Access Token 만료 시간은 0보다 커야 합니다.");
                });
    }

    // Access Token 만료 시간이 음수인 경우 유효성 검증
    // 컨텍스트 시작 실패 및 만료 시간 범위 검증 오류 발생 여부 확인
    @Test
    @DisplayName("Access Token 만료 시간이 음수이면 컨텍스트 시작에 실패해야 한다.")
    void negativeAccessTokenExpiration() {

        // given
        contextRunner.withPropertyValues(
                "jwt.secret-key=test-secret-key",
                "jwt.access-token-expiration=-30m")

                // when
                .run(context -> {

                    // then
                    assertThat(context).hasFailed();

                    Throwable startupFailure = context.getStartupFailure();

                    assertThat(startupFailure).isInstanceOf(ConfigurationPropertiesBindException.class);
                    assertThat(startupFailure).hasStackTraceContaining("Access Token 만료 시간은 0보다 커야 합니다.");
                });
    }

    // Access Token 만료 시간 설정이 누락된 경우 유효성 검증
    // 컨텍스트 시작 실패 및 필수 설정값 검증 오류 발생 여부 확인
    @Test
    @DisplayName("Access Token 만료 시간이 없으면 컨텍스트 시작에 실패해야 한다.")
    void missingAccessTokenExpiration() {

        // given
        contextRunner.withPropertyValues(
                "jwt.secret-key=test-secret-key")

                // when
                .run(context -> {

                    // then
                    assertThat(context).hasFailed();

                    Throwable startupFailure = context.getStartupFailure();

                    assertThat(startupFailure).isInstanceOf(ConfigurationPropertiesBindException.class);
                    assertThat(startupFailure).hasStackTraceContaining("Access Token 만료 시간은 필수 설정값입니다.");
                });
    }

    // JWT 비밀키가 빈 문자열인 경우 유효성 검증
    // 컨텍스트 시작 실패 및 비밀키 검증 오류 발생 여부 확인
    @Test
    @DisplayName("JWT 비밀키가 빈 문자열이면 컨텍스트 시작에 실패해야 한다.")
    void blankSecretKey() {

        // given
        contextRunner.withPropertyValues(
                "jwt.secret-key=",
                "jwt.access-token-expiration=30m")

                // when
                .run(context -> {

                    // then
                    assertThat(context).hasFailed();

                    Throwable startupFailure = context.getStartupFailure();

                    assertThat(startupFailure).isInstanceOf(ConfigurationPropertiesBindException.class);
                    assertThat(startupFailure).hasStackTraceContaining("JWT 비밀키는 필수 설정값입니다.");
                });
    }

    // JWT 비밀키 설정 자체가 누락된 경우 유효성 검증
    // 컨텍스트 시작 실패 및 필수 설정값 검증 오류 발생 여부 확인
    @Test
    @DisplayName("JWT 비밀키 설정 자체를 전달하지 않으면 컨텍스트 시작에 실패해야 한다.")
    void missingSecretKey() {

        // given
        contextRunner.withPropertyValues(
                "jwt.access-token-expiration=30m")

                // when
                .run(context -> {

                    // then
                    assertThat(context).hasFailed();

                    Throwable startupFailure = context.getStartupFailure();

                    assertThat(startupFailure).isInstanceOf(ConfigurationPropertiesBindException.class);
                    assertThat(startupFailure).hasStackTraceContaining("JWT 비밀키는 필수 설정값입니다.");
                });
    }

    // 테스트에 필요한 JWT 설정 객체만 등록
    @Configuration(proxyBeanMethods = false)
    @EnableConfigurationProperties(JwtProperties.class)
    static class TestConfig {

    }

}
