package com.calogie.backend.security.refresh;

import java.security.SecureRandom;
import java.util.Base64;

import org.springframework.stereotype.Component;

// 암호학적으로 안전한 무작위 문자열 기반의 Refresh Token 생성
// 난수 바이트를 Base64 URL 방식으로 인코딩하여 토큰 원문 반환
@Component
public class RefreshTokenProvider {

    // 암호학적으로 안전한 난수 생성 객체를 재사용
    private final SecureRandom secureRandom = new SecureRandom();

    // Refresh Token 생성에 사용할 난수 바이트 길이 (256bit)
    private static final int TOKEN_BYTE_LENGTH = 32;


    // 32byte의 암호학적으로 안전한 난수를 생성
    // Base64 URL 인코딩 및 패딩 제거를 적용한 Refresh Token 원문 반환
    public String generateRefreshToken() {

        byte[] bytes = new byte[TOKEN_BYTE_LENGTH];

        // nextBytes(): 전달받은 배열을 암호학적으로 안전한 난수로 채움
        secureRandom.nextBytes(bytes);

        // URL에 안전한 문자 구성을 사용하고 패딩(=)을 제거하는 인코더 설정
        Base64.Encoder encoder = Base64.getUrlEncoder().withoutPadding();

        // 난수 바이트 배열을 43자의 Base64 URL 문자열로 변환
        String encoded = encoder.encodeToString(bytes);

        return encoded;
    }

}
