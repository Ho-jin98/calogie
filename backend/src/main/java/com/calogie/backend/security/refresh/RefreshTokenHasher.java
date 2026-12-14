package com.calogie.backend.security.refresh;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

import org.springframework.stereotype.Component;

// Refresh Token 원문을 SHA-256으로 해시 처리
// 해시 결과를 64자의 16진수 문자열로 반환
@Component
public class RefreshTokenHasher {

    private static final String HASH_ALGORITHM = "SHA-256";

    // Refresh Token 원문을 SHA-256으로 해시 처리
    // DB 저장 및 조회에 사용할 16진수 문자열 반환
    public String hashRefreshToken(String refreshToken) {

        try {

            // 스레드 간 객체 공유를 방지하기 위해 호출마다 생성
            MessageDigest messageDigest = MessageDigest.getInstance(HASH_ALGORITHM);

            // Refresh Token 원문을 UTF-8 바이트 배열로 변환
            byte[] bytes = refreshToken.getBytes(StandardCharsets.UTF_8);

            // SHA-256 해시 처리를 통해 32byte의 해시값 생성
            byte[] hashBytes = messageDigest.digest(bytes);

            // 해시 바이트 배열을 64자의 소문자 16진수 문자열로 변환
            HexFormat hexFormat = HexFormat.of();

            String hex = hexFormat.formatHex(hashBytes);

            return hex;

        } catch (NoSuchAlgorithmException e) {

            throw new IllegalStateException(
                    "SHA-256 해시 알고리즘을 사용할 수 없습니다.", e);

        }

    }

}
