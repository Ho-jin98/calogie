package com.calogie.backend.security.config;

import java.util.Base64;

import javax.crypto.SecretKey;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.calogie.backend.security.jwt.JwtProperties;

import io.jsonwebtoken.security.Keys;

// JWT 서명 및 검증에 필요한 비밀키 설정을 담당하는 클래스
// 외부 설정값을 기반으로 SecretKey 객체를 생성하여 Spring Bean으로 등록
@Configuration(proxyBeanMethods = false)
public class JwtConfig {

    // Base64 비밀키 문자열을 디코딩하여 HMAC용 SecretKey 생성
    // 애플리케이션 시작 시 비밀키를 초기화하고 Spring Bean으로 등록
    @Bean
    public SecretKey jwtSecretKey(JwtProperties jwtProperties) {

        // Base64로 인코딩된 비밀키 문자열을 원본 바이트 배열로 복원
        byte[] keyBytes = Base64.getDecoder().decode(jwtProperties.secretKey());

        // 바이트 배열을 HMAC 서명에 사용할 SecretKey 객체로 변환
        // 키 길이가 256bit(32byte) 미만이면 WeakKeyException 발생
        SecretKey key = Keys.hmacShaKeyFor(keyBytes);

        return key;
    }

}
