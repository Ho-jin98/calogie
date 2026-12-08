package com.calogie.backend.security.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;

import com.calogie.backend.security.handler.CustomAccessDeniedHandler;
import com.calogie.backend.security.handler.CustomAuthenticationEntryPoint;

import lombok.RequiredArgsConstructor;

// Spring Security의 보안 필터 체인 및 인증·인가 정책을 구성하는 설정 클래스
@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final CustomAuthenticationEntryPoint customAuthenticationEntryPoint;
    private final CustomAccessDeniedHandler customAccessDeniedHandler;

    // HTTP 요청에 적용할 Spring Security 보안 필터 체인 구성
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                // 회원가입 POST 요청만 CSRF 검증 대상에서 제외
                .csrf(csrf -> csrf.ignoringRequestMatchers(PathPatternRequestMatcher.pathPattern(
                        HttpMethod.POST, "/api/v1/auth/signup")))
                // JWT 기반 인증을 위해 HTTP Session에 인증 정보를 유지하지 않음
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // 자체 JWT 인증 방식을 사용하므로 기본 로그인 방식 비활성화
                .formLogin(form -> form.disable())
                .httpBasic(basic -> basic.disable())
                // 자체 로그아웃 API를 구현하므로 기본 로그아웃 기능 비활성화
                .logout(logout -> logout.disable())
                // 인증, 인가 실패 시 공통 오류 응답을 반환하도록 Handler 설정
                .exceptionHandling(exception -> exception
                        .authenticationEntryPoint(customAuthenticationEntryPoint)
                        .accessDeniedHandler(customAccessDeniedHandler))
                // 회원가입은 인증 없이 접근을 허용하고 나머지 요청은 인증 요구
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/signup").permitAll()
                        .anyRequest().authenticated());

        return http.build();
    }

}
