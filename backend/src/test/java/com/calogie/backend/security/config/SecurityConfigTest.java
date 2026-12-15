package com.calogie.backend.security.config;

import static org.hamcrest.Matchers.nullValue;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.result.MockMvcResultMatchers;

import com.calogie.backend.domain.auth.controller.AuthController;
import com.calogie.backend.domain.auth.dto.request.SignupRequestDto;
import com.calogie.backend.domain.auth.dto.response.SignupResponseDto;
import com.calogie.backend.domain.auth.service.AuthService;
import com.calogie.backend.global.response.ApiResponseFactory;
import com.calogie.backend.security.fixture.SecurityTestController;
import com.calogie.backend.security.handler.CustomAccessDeniedHandler;
import com.calogie.backend.security.handler.CustomAuthenticationEntryPoint;
import com.calogie.backend.security.response.SecurityResponseWriter;

import tools.jackson.databind.json.JsonMapper;

// 실제 SecurityFilterChain이 설정된 보안 정책대로 동작하는지 검증하는 테스트 클래스
// 실제 AuthController를 통해 회원가입 API의 접근 허용 정책을 검증하고,
// SecurityTestController를 통해 비즈니스 로직과 독립적으로 공통 접근 제어 정책을 검증

@WebMvcTest({
        AuthController.class,
        SecurityTestController.class
})
@Import({
        SecurityConfig.class,
        CustomAuthenticationEntryPoint.class,
        CustomAccessDeniedHandler.class,
        SecurityResponseWriter.class,
        ApiResponseFactory.class
})
public class SecurityConfigTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JsonMapper jsonMapper;

    @MockitoBean
    private AuthService authService;

    // Spring 테스트 Context에서 사용할 Clock을 Mock Bean으로 등록
    @MockitoBean
    private Clock clock;

    // 응답 생성 시각 및 초 미만 정밀도를 검증하기 위한 고정 시각
    private final Instant fixedTime = Instant.parse("2026-12-15T08:00:00.123456789Z");

    // 실제 시스템 시각에 의존하지 않도록 UTC 기반 고정 Clock 생성
    private final Clock fixedClock = Clock.fixed(fixedTime, ZoneOffset.UTC);

    // 각 테스트 실행 전 Mock Clock이 고정된 시각을 반환하도록 설정
    @BeforeEach
    void setUp() {
        when(clock.instant()).thenReturn(fixedClock.instant());
        when(clock.getZone()).thenReturn(fixedClock.getZone());
    }

    // 인증 정보 및 CSRF 토큰 없이 회원가입 API에 접근할 수 있는지 검증
    // Security 필터를 통과하여 HTTP 201 성공 응답이 반환되는지 확인
    @Test
    @DisplayName("미인증 상태에서 CSRF 토큰 없이 회원가입 API에 접근할 수 있다.")
    void signupWithoutAuthenticationAndCsrf() throws Exception {

        // given
        SignupRequestDto requestDto = new SignupRequestDto(
                "테스트유저",
                "test1@example.com",
                "Test1234!");

        SignupResponseDto responseDto = new SignupResponseDto(1L);

        when(authService.signup(requestDto)).thenReturn(responseDto);

        String requestBody = jsonMapper.writeValueAsString(requestDto);

        // when
        String url = "/api/v1/auth/signup";

        MockHttpServletRequestBuilder requestBuilder = MockMvcRequestBuilders.post(url)
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody);
        ResultActions result = mockMvc.perform(requestBuilder);

        // then
        result.andExpect(MockMvcResultMatchers.status().isCreated())
                .andExpect(MockMvcResultMatchers.content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(MockMvcResultMatchers.jsonPath("$.code").value("SIGNUP_SUCCESS"))
                .andExpect(MockMvcResultMatchers.jsonPath("$.message").value("회원가입을 축하드립니다."))
                .andExpect(MockMvcResultMatchers.jsonPath("$.data.id").value(1))
                .andExpect(MockMvcResultMatchers.jsonPath("$.timestamp").isString())
                .andExpect(MockMvcResultMatchers.jsonPath("$.timestamp").value(fixedTime.toString()));

        verify(authService, times(1)).signup(requestDto);
    }

    // 미인증 상태에서 보호 경로에 접근하는 상황 검증
    // Security 필터가 요청을 차단하고 HTTP 401 공통 오류 응답을 반환하는지 확인
    @Test
    @DisplayName("미인증 상태에서 보호 경로에 접근하면 401 오류 응답을 반환한다.")
    void accessProtectedEndpointWithoutAuthentication() throws Exception {

        // given
        String url = "/test/security/protected";

        // when
        MockHttpServletRequestBuilder requestBuilder = MockMvcRequestBuilders.get(url);
        ResultActions result = mockMvc.perform(requestBuilder);

        // then

        result.andExpect(MockMvcResultMatchers.status().isUnauthorized())
                .andExpect(MockMvcResultMatchers.content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(MockMvcResultMatchers.content().encoding(StandardCharsets.UTF_8.name()))
                .andExpect(MockMvcResultMatchers.jsonPath("$.code").value("UNAUTHORIZED"))
                .andExpect(MockMvcResultMatchers.jsonPath("$.message").value("인증이 필요한 요청입니다."))
                .andExpect(MockMvcResultMatchers.jsonPath("$.data").value(nullValue()))
                .andExpect(MockMvcResultMatchers.jsonPath("$.timestamp").isString())
                .andExpect(MockMvcResultMatchers.jsonPath("$.timestamp").value(fixedTime.toString()));
    }

    // CSRF 토큰 없이 보호 경로에 POST 요청을 전달하는 상황 검증
    // CSRF 검증에 의해 요청이 차단되고 HTTP 403 공통 오류 응답이 반환되는지 확인
    @Test
    @DisplayName("CSRF 토큰 없이 보호 경로에 POST 요청하면 403 오류 응답을 반환한다.")
    void accessProtectedEndpointWithoutCsrf() throws Exception {

        // given
        String url = "/test/security/protected";

        // when
        MockHttpServletRequestBuilder requestBuilder = MockMvcRequestBuilders.post(url);
        ResultActions result = mockMvc.perform(requestBuilder);

        // then
        result.andExpect(MockMvcResultMatchers.status().isForbidden())
                .andExpect(MockMvcResultMatchers.content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(MockMvcResultMatchers.content().encoding(StandardCharsets.UTF_8.name()))
                .andExpect(MockMvcResultMatchers.jsonPath("$.code").value("FORBIDDEN"))
                .andExpect(MockMvcResultMatchers.jsonPath("$.message").value("접근 권한이 없습니다."))
                .andExpect(MockMvcResultMatchers.jsonPath("$.data").value(nullValue()))
                .andExpect(MockMvcResultMatchers.jsonPath("$.timestamp").isString())
                .andExpect(MockMvcResultMatchers.jsonPath("$.timestamp").value(fixedTime.toString()));
    }

    // 인증된 사용자가 보호 경로에 접근하는 상황 검증
    // Security 필터를 통과하여 테스트 전용 Controller의 정상 응답이 반환되는지 확인
    @Test
    @WithMockUser
    @DisplayName("인증된 사용자가 보호 경로에 접근하면 200 응답을 반환한다.")
    void accessProtectedEndpointWithAuthentication() throws Exception {

        // given
        String url = "/test/security/protected";

        // when
        MockHttpServletRequestBuilder requestBuilder = MockMvcRequestBuilders.get(url);
        ResultActions result = mockMvc.perform(requestBuilder);

        // then
        result.andExpect(MockMvcResultMatchers.status().isOk())
                .andExpect(MockMvcResultMatchers.content().contentTypeCompatibleWith(MediaType.TEXT_PLAIN))
                .andExpect(MockMvcResultMatchers.content().string("success"))
                .andExpect(MockMvcResultMatchers.handler().handlerType(SecurityTestController.class))
                .andExpect(MockMvcResultMatchers.handler().methodName("getProtectedResource"));
    }

}
