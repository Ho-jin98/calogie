package com.calogie.backend.security.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;

import com.calogie.backend.security.cookie.CookieProperties;

// Cookie 기반 CSRF Token 저장소를 구성하는 설정 클래스
// HTTP Session을 사용하지 않고 공통 Cookie 보안 정책을 적용
@Configuration
public class CsrfConfig {

    // CSRF Token의 생성, 저장 및 조회에 사용할 Repository를 Bean으로 등록
    // CookieProperties를 주입받아 환경별 Secure 설정 적용
    @Bean
    public CookieCsrfTokenRepository csrfTokenRepository(CookieProperties cookieProperties) {

        CookieCsrfTokenRepository repository = new CookieCsrfTokenRepository();

        // Spring Security가 CSRF Cookie를 생성하기 직전에 실행할 설정 로직 등록
        // 전달받은 Builder를 통해 사용자 정의 Cookie 보안 속성 적용
        repository.setCookieCustomizer(builder -> {
            builder.httpOnly(true);
            builder.secure(cookieProperties.secure());
            builder.sameSite("Lax");
            builder.path("/api/v1/auth");
        });

        return repository;
    }
}
