package com.calogie.backend.security.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Base64;

import javax.crypto.SecretKey;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;

import com.calogie.backend.security.jwt.JwtProperties;

import io.jsonwebtoken.security.WeakKeyException;

// JWT 서명에 사용할 SecretKey 객체의 생성 및 유효성 검증 테스트
// 정상 비밀키 생성과 잘못된 비밀키 설정에 따른 컨텍스트 시작 실패를 검증
public class JwtConfigTest {

    // JWT 설정 객체 및 비밀키 생성 설정을 등록하여 테스트용 ApplicationContext 구성
    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withUserConfiguration(TestConfig.class, JwtConfig.class);

    // 정상적인 Base64 비밀키에 대한 SecretKey 생성 검증
    // Bean 등록 및 원본 키 데이터, 키 길이, 알고리즘 일치 여부 확인
    @Test
    @DisplayName("정상적인 JWT 비밀키가 설정되면 SecretKey가 생성되어야 한다.")
    void validSecretKey() {

        // given

        // 테스트용 32byte 배열 생성 후 Base64로 인코딩
        byte[] keyBytes = new byte[32];
        String encodedKey = Base64.getEncoder().encodeToString(keyBytes);

        contextRunner.withPropertyValues(
                "jwt.secret-key=" + encodedKey,
                "jwt.access-token-expiration=30m")

                // when
                .run(context -> {

                    // then

                    // ApplicationContext 정상 시작 및 SecretKey Bean 단일 등록 검증
                    assertThat(context).hasNotFailed();
                    assertThat(context).hasSingleBean(SecretKey.class);

                    // 등록된 SecretKey Bean 조회
                    SecretKey key = context.getBean(SecretKey.class);

                    // 원본 바이트 배열과 실제 비밀키의 요소, 개수 및 순서 일치 여부 검증
                    assertThat(key.getEncoded()).containsExactly(keyBytes);

                    // 비밀키 길이가 32byte인지 검증
                    assertThat(key.getEncoded()).hasSize(32);

                    // 생성된 비밀키의 HMAC 알고리즘 검증
                    assertThat(key.getAlgorithm()).isEqualTo("HmacSHA256");
                });
    }

    // 잘못된 Base64 형식의 비밀키에 대한 유효성 검증
    // 컨텍스트 시작 실패 및 Base64 디코딩 예외 발생 여부 확인
    @Test
    @DisplayName("JWT 비밀키가 잘못된 Base64 형식이면 컨텍스트 시작에 실패해야 한다.")
    void invalidBase64SecretKey() {

        // given
        contextRunner.withPropertyValues(
                "jwt.secret-key=invalid-base64!@#",
                "jwt.access-token-expiration=30m")

                // when
                .run(context -> {

                    // then
                    assertThat(context).hasFailed();

                    Throwable startupFailure = context.getStartupFailure();

                    // 근본 원인 예외가 Base64 디코딩 실패로 인한 IllegalArgumentException인지 검증
                    assertThat(startupFailure).hasRootCauseInstanceOf(IllegalArgumentException.class);
                });
    }

    // 최소 키 길이를 충족하지 못하는 JWT 비밀키에 대한 검증
    // 컨텍스트 시작 실패 및 WeakKeyException 발생 여부 확인
    @Test
    @DisplayName("JWT 비밀키가 32byte 미만이면 컨텍스트 시작에 실패해야 한다.")
    void weakSecretKey() {

        // given

        // HS256의 최소 허용 키 길이(32byte)보다 1byte 작은 경계값으로 검증
        byte[] keyBytes = new byte[31];
        String encodedKey = Base64.getEncoder().encodeToString(keyBytes);

        contextRunner.withPropertyValues(
                "jwt.secret-key=" + encodedKey,
                "jwt.access-token-expiration=30m")

                // when
                .run(context -> {

                    // then
                    assertThat(context).hasFailed();

                    Throwable startupFailure = context.getStartupFailure();

                    // 근본 원인 예외가 키 길이 부족으로 인한 WeakKeyException인지 검증
                    assertThat(startupFailure).hasRootCauseInstanceOf(WeakKeyException.class);
                });
    }

    // 테스트에 필요한 JWT 설정 객체 등록
    @Configuration(proxyBeanMethods = false)
    @EnableConfigurationProperties(JwtProperties.class)
    static class TestConfig {

    }
}
