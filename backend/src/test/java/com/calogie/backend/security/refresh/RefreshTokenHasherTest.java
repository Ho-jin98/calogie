package com.calogie.backend.security.refresh;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

// RefreshTokenHasher의 SHA-256 해시 기능을 검증
// 해시 길이, 문자 구성, 입력값에 따른 해시 결과 및 알고리즘 정확성 확인
public class RefreshTokenHasherTest {

    private final RefreshTokenHasher refreshTokenHasher = new RefreshTokenHasher();

    // Refresh Token의 정상적인 해시 처리 여부 검증
    // 생성된 해시값이 비어 있지 않고 64자의 문자열인지 확인
    @Test
    @DisplayName("Refresh Token의 해시값은 정상적으로 생성되며 문자열의 길이는 64자여야 한다.")
    void hashRefreshToken() {

        // given

        // 해시 처리에 사용할 테스트 문자열 준비
        String refreshToken = "test-refresh-token";

        // when

        // Refresh Token 원문을 해시 처리하고 반환된 해시값 저장
        String hashRefreshToken = refreshTokenHasher.hashRefreshToken(refreshToken);

        // then

        // 해시값이 null 또는 빈 문자열이 아닌지 검증
        assertThat(hashRefreshToken).isNotNull();
        assertThat(hashRefreshToken).isNotEmpty();

        // SHA-256 해시의 16진수 문자열 길이 검증
        assertThat(hashRefreshToken).hasSize(64);
    }

    // SHA-256 해시값의 문자 구성 검증
    // 소문자 16진수 문자로만 구성되어 있는지 확인
    @Test
    @DisplayName("Refresh Token의 해시값은 소문자 16진수 문자로만 구성되어야 한다.")
    void hashCharacterFormat() {

        // given
        String refreshToken = "test-refresh-token";

        // when
        String hashRefreshToken = refreshTokenHasher.hashRefreshToken(refreshToken);

        // then

        // 숫자 0~9와 영문 소문자 a~f로만 구성되어 있는지 검증
        assertThat(hashRefreshToken).matches("^[0-9a-f]+$");
    }

    // SHA-256 해시의 결정적 특성 검증
    // 동일한 입력값에 대해 동일한 해시값이 생성되는지 확인
    @Test
    @DisplayName("동일한 Refresh Token은 동일한 해시값을 생성해야 한다.")
    void sameTokenProducesSameHash() {

        // given
        String refreshToken = "test-refresh-token";

        // when

        // 동일한 입력값을 두 번 해시 처리
        String firstHash = refreshTokenHasher.hashRefreshToken(refreshToken);
        String secondHash = refreshTokenHasher.hashRefreshToken(refreshToken);

        // then

        // 두 해시값이 동일한지 검증
        assertThat(firstHash).isEqualTo(secondHash);
    }

    // 서로 다른 입력값의 해시 결과 비교
    // 두 테스트 입력에 대해 서로 다른 해시값이 생성되는지 확인
    @Test
    @DisplayName("서로 다른 테스트 토큰의 해시값은 일치하지 않아야 한다.")
    void differentTokensProduceDifferentHashes() {

        // given

        // 서로 다른 두 테스트 문자열 준비
        String firstToken = "test-refresh-token-1";
        String secondToken = "test-refresh-token-2";

        // when

        // 각 입력값에 대한 해시값 생성
        String firstHash = refreshTokenHasher.hashRefreshToken(firstToken);
        String secondHash = refreshTokenHasher.hashRefreshToken(secondToken);

        // then

        // 두 테스트 입력의 해시값이 서로 다른지 검증
        assertThat(firstHash).isNotEqualTo(secondHash);
    }

    // 알려진 SHA-256 해시값을 이용한 구현 정확성 검증
    // 고정된 입력값에 대한 실제 해시값과 기대값 비교
    @Test
    @DisplayName("SHA-256 해시 결과는 알려진 해시값과 일치해야 한다.")
    void matchesKnownSha256Hash() {

        // given
        String refreshToken = "abc";

        // 문자열 abc에 대한 알려진 SHA-256 해시값
        String expectedHash = "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad";

        // when
        String actualHash = refreshTokenHasher.hashRefreshToken(refreshToken);

        // then
        
        // 실제 해시값과 알려진 해시값이 일치하는지 검증
        assertThat(actualHash).isEqualTo(expectedHash);
    }

}
