package com.calogie.backend.security.refresh;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Base64;
import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

// RefreshTokenProvider의 Opaque Refresh Token 생성 기능을 검증
// 토큰 길이, 문자 구성, 디코딩 결과 및 반복 생성 시 중복 여부 확인
public class RefreshTokenProviderTest {

    // Spring Context 없이 테스트 대상 객체를 직접 생성
    private final RefreshTokenProvider refreshTokenProvider = new RefreshTokenProvider();

    // 정상적인 Refresh Token 생성 여부 검증
    // 생성된 토큰이 비어 있지 않고 43자의 문자열인지 확인
    @Test
    @DisplayName("Refresh Token은 정상적으로 생성되어야 하며 문자열의 길이는 43자여야 한다.")
    void generateRefreshToken() {

        // given

        // when
        String refreshToken = refreshTokenProvider.generateRefreshToken();

        // then

        // 토큰이 null 또는 빈 문자열이 아닌지 검증
        assertThat(refreshToken).isNotNull();
        assertThat(refreshToken).isNotEmpty();

        // Base64 URL 인코딩 및 패딩 제거 결과가 43자인지 검증
        assertThat(refreshToken).hasSize(43);
    }

    // Refresh Token의 Base64 URL 문자 구성 검증
    // 허용된 문자로만 구성되며 패딩 문자가 포함되지 않는지 확인
    @Test
    @DisplayName("Refresh Token은 Base64 URL 문자로만 구성되며 패딩을 포함하지 않아야 한다.")
    void refreshTokenCharacterFormat() {

        // when
        String refreshToken = refreshTokenProvider.generateRefreshToken();

        // then

        // Base64 URL에서 허용하는 문자로만 구성되어 있는지 검증
        assertThat(refreshToken).matches("^[A-Za-z0-9_-]+$");

        // 일반 Base64의 특수문자 및 패딩 문자가 포함되지 않았는지 검증
        assertThat(refreshToken).doesNotContain("+", "/", "=");
    }

    // Refresh Token의 Base64 URL 디코딩 결과 검증
    // 디코딩된 바이트 배열의 길이가 32byte인지 확인
    @Test
    @DisplayName("Refresh Token을 디코딩하면 32byte의 배열이 반환되어야 한다.")
    void decodedTokenByteLength() {

        // given
        String refreshToken = refreshTokenProvider.generateRefreshToken();

        // when

        // Base64 URL 방식에 대응하는 디코더 생성
        Base64.Decoder decoder = Base64.getUrlDecoder();

        // 인코딩된 토큰 문자열을 바이트 배열로 복원
        byte[] decodedRefreshToken = decoder.decode(refreshToken);

        // then

        // 토큰 생성에 사용한 난수 바이트 길이와 일치하는지 검증
        assertThat(decodedRefreshToken).hasSize(32);
    }

    // Refresh Token 반복 생성 시 중복 발생 여부 검증
    // 1,000개의 토큰을 생성하여 서로 다른 값인지 확인
    @Test
    @DisplayName("Refresh Token을 1000회 생성했을 때 중복된 토큰이 없어야 한다.")
    void generateUniqueRefreshTokens() {

        // given
        int generateTokenCount = 1000;

        // 중복된 토큰을 허용하지 않는 Set 생성
        Set<String> tokens = new HashSet<>();

        // when

        // Refresh Token을 1,000회 생성하여 Set에 저장
        for (int i = 0; i < generateTokenCount; i++) {

            tokens.add(refreshTokenProvider.generateRefreshToken());
        }

        // then

        // 생성 횟수와 Set의 요소 개수를 비교하여 중복 여부 검증
        assertThat(tokens).hasSize(generateTokenCount);
    }

}
