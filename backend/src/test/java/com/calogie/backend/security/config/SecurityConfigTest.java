package com.calogie.backend.security.config;

import static org.assertj.core.api.Assertions.assertThat;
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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.result.MockMvcResultMatchers;

import com.calogie.backend.domain.auth.controller.AuthController;
import com.calogie.backend.domain.auth.dto.request.SignupRequestDto;
import com.calogie.backend.domain.auth.dto.response.SignupResponseDto;
import com.calogie.backend.domain.auth.service.AuthService;
import com.calogie.backend.global.response.ApiResponseFactory;
import com.calogie.backend.security.cookie.CookieProperties;
import com.calogie.backend.security.fixture.SecurityTestController;
import com.calogie.backend.security.handler.CustomAccessDeniedHandler;
import com.calogie.backend.security.handler.CustomAuthenticationEntryPoint;
import com.calogie.backend.security.response.SecurityResponseWriter;

import jakarta.servlet.http.Cookie;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

// 실제 SecurityFilterChain이 설정된 보안 정책대로 동작하는지 검증하는 테스트 클래스
// 실제 AuthController를 통해 회원가입 API의 접근 허용 정책을 검증하고,
// SecurityTestController를 통해 비즈니스 로직과 독립적으로 공통 접근 제어 정책을 검증

@WebMvcTest(controllers = {
        AuthController.class,
        SecurityTestController.class
}, properties = "cookie.secure=true")
@EnableConfigurationProperties(CookieProperties.class)
@Import({
        SecurityConfig.class,
        CsrfConfig.class,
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

    // 일반 보호 경로의 POST 요청은 CSRF 검증 대상에서 제외되는지 확인
    // CSRF 검증이 아닌 사용자 인증 정책에 의해 요청이 차단되는지 검증
    @Test
    @DisplayName("일반 보호 경로에 인증 정보와 CSRF Token 없이 POST 요청하면 401 응답을 반환한다.")
    void accessProtectedEndpointWithoutAuthenticationAndCsrf() throws Exception {

        // given
        String url = "/test/security/protected";

        // when
        MockHttpServletRequestBuilder requestBuilder = MockMvcRequestBuilders.post(url);
        ResultActions result = mockMvc.perform(requestBuilder);

        // then

        // CSRF 검증 실패에 해당하는 403이 아닌,
        // 사용자 인증 실패에 해당하는 401 응답이 반환되는지 검증
        result.andExpect(MockMvcResultMatchers.status().isUnauthorized())
                .andExpect(MockMvcResultMatchers.content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(MockMvcResultMatchers.content().encoding(StandardCharsets.UTF_8.name()))
                .andExpect(MockMvcResultMatchers.jsonPath("$.code").value("UNAUTHORIZED"))
                .andExpect(MockMvcResultMatchers.jsonPath("$.message").value("인증이 필요한 요청입니다."))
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

    // 미인증 상태에서 CSRF Token 발급 API에 접근할 수 있는지 검증
    // 응답 Body의 마스킹된 Token과 CSRF Cookie가 정상적으로 반환되는지 확인
    @Test
    @DisplayName("미인증 상태에서도 CSRF Token을 발급받을 수 있어야 한다.")
    void issueCsrfTokenWithoutAuthentication() throws Exception {

        // given
        String url = "/api/v1/auth/csrf";

        // when
        // 인증 정보 및 기존 CSRF Cookie 없이 Token 발급 요청
        MockHttpServletRequestBuilder requestBuilder = MockMvcRequestBuilders.get(url);
        ResultActions result = mockMvc.perform(requestBuilder);

        // then
        // 인증 없이 Security 필터를 통과하고 공통 성공 응답이 반환되는지 검증
        result.andExpect(MockMvcResultMatchers.status().isOk())
                .andExpect(MockMvcResultMatchers.content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(MockMvcResultMatchers.jsonPath("$.code").value("CSRF_TOKEN_ISSUE_SUCCESS"))
                .andExpect(MockMvcResultMatchers.jsonPath("$.message").value("CSRF Token이 발급되었습니다."))

                // 클라이언트가 CSRF 검증 요청 시 사용할 Header 이름 검증
                .andExpect(MockMvcResultMatchers.jsonPath("$.data.headerName").value("X-XSRF-TOKEN"))

                // CSRF Token은 무작위로 생성되고 마스킹되므로 특정 값과 비교하지 않고,
                // 문자열 타입이며 비어 있지 않은 값이 반환되는지 검증
                .andExpect(MockMvcResultMatchers.jsonPath("$.data.token").isString())
                .andExpect(MockMvcResultMatchers.jsonPath("$.data.token").isNotEmpty())
                .andExpect(MockMvcResultMatchers.jsonPath("$.timestamp").value(fixedTime.toString()))

                // CSRF Token이 포함된 응답이 캐시에 저장되지 않도록 설정되었는지 검증
                .andExpect(MockMvcResultMatchers.header().string("Cache-Control", "no-store"))

                // CookieCsrfTokenRepository가 CSRF Token의 검증 기준값을 저장하기 위한
                // XSRF-TOKEN Cookie를 HTTP 응답에 포함했는지 검증
                .andExpect(MockMvcResultMatchers.cookie().exists("XSRF-TOKEN"));
    }

    // CSRF Token 발급 시 설정한 Cookie 보안 정책이 적용되는지 검증
    // CsrfConfig에서 구성한 Cookie 속성이 실제 HTTP 응답에 반영되는지 확인
    @Test
    @DisplayName("CSRF Cookie 발급 시 설정한 보안 속성이 적용되어야 한다.")
    void issueCsrfTokenWithCookieAttributes() throws Exception {

        // given
        String url = "/api/v1/auth/csrf";

        // when
        MockHttpServletRequestBuilder requestBuilder = MockMvcRequestBuilders.get(url);
        ResultActions result = mockMvc.perform(requestBuilder);

        // then
        result.andExpect(MockMvcResultMatchers.status().isOk())
                .andExpect(MockMvcResultMatchers.cookie().exists("XSRF-TOKEN"))

                // JavaScript를 통한 Cookie 직접 접근 제한 및
                // HTTPS 기반 Cookie 전송 정책이 적용되었는지 검증
                .andExpect(MockMvcResultMatchers.cookie().httpOnly("XSRF-TOKEN", true))
                .andExpect(MockMvcResultMatchers.cookie().secure("XSRF-TOKEN", true))

                // Cross-Site 요청 시 Cookie 전송을 제한하고,
                // 인증 관련 API 경로에만 Cookie가 전송되도록 설정되었는지 검증
                .andExpect(MockMvcResultMatchers.cookie().attribute("XSRF-TOKEN", "SameSite", "Lax"))
                .andExpect(MockMvcResultMatchers.cookie().path("XSRF-TOKEN", "/api/v1/auth"))

                // Domain 속성을 지정하지 않는 Host-only Cookie 정책 검증
                .andExpect(MockMvcResultMatchers.cookie().domain("XSRF-TOKEN", nullValue()))

                // 별도의 유지 기간을 지정하지 않는 Session Cookie 정책 검증,
                // Servlet Cookie에서 Max-Age가 -1이면 유지 기간을 지정하지 않았음을 의미
                .andExpect(MockMvcResultMatchers.cookie().maxAge("XSRF-TOKEN", -1));
    }

    // CSRF 보호 대상 API에 Token 없이 요청하면 Security 필터에서 차단되는지 검증
    // 로그인, 토큰 재발급, 로그아웃 요청에 동일한 CSRF 전용 오류 응답이 반환되는지 확인
    @ParameterizedTest
    @ValueSource(strings = {
            "/api/v1/auth/login",
            "/api/v1/auth/token/refresh",
            "/api/v1/auth/logout"
    })
    @DisplayName("CSRF 보호 대상 API에 CSRF Token 없이 요청하면 403 오류 응답을 반환해야 한다.")
    void accessCsrfProtectedEndpointWithoutCsrfToken(String url) throws Exception {

        // when

        // @ValueSource에서 전달받은 각 경로에 CSRF Cookie 및 Header 없이 POST 요청
        MockHttpServletRequestBuilder requestBuilder = MockMvcRequestBuilders.post(url);
        ResultActions result = mockMvc.perform(requestBuilder);

        // then

        // 사용자 인증 및 Controller 도달 이전에 CSRF 검증이 실패하여,
        // HTTP 403 상태와 CSRF 전용 오류 코드인 INVALID_CSRF_TOKEN이 반환되는지 검증
        result.andExpect(MockMvcResultMatchers.status().isForbidden())
                .andExpect(MockMvcResultMatchers.content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(MockMvcResultMatchers.content().encoding(StandardCharsets.UTF_8.name()))
                .andExpect(MockMvcResultMatchers.jsonPath("$.code").value("INVALID_CSRF_TOKEN"))
                .andExpect(MockMvcResultMatchers.jsonPath("$.message").value("CSRF Token이 유효하지 않습니다."))
                .andExpect(MockMvcResultMatchers.jsonPath("$.data").value(nullValue()))
                .andExpect(MockMvcResultMatchers.jsonPath("$.timestamp").value(fixedTime.toString()));
    }

    // CSRF Cookie와 유효하지 않은 Header Token을 함께 전달하는 상황 검증
    // CSRF 검증 실패 시 CSRF 전용 오류 응답이 반환되는지 확인
    @ParameterizedTest
    @ValueSource(strings = {
            "/api/v1/auth/login",
            "/api/v1/auth/token/refresh",
            "/api/v1/auth/logout"
    })
    @DisplayName("CSRF 보호 대상 API에 잘못된 CSRF Token을 전달하면 403 오류 응답을 반환해야 한다.")
    void accessCsrfProtectedEndpointWithInvalidCsrfToken(String url) throws Exception {

        // when

        // cookie(): 서버가 CSRF 검증 기준값으로 사용할 Cookie를 요청에 추가
        // header(): 클라이언트가 직접 전달하는 CSRF 검증용 Header 추가
        MockHttpServletRequestBuilder requestBuilder = MockMvcRequestBuilders.post(url)
                .cookie(new Cookie("XSRF-TOKEN", "testCsrfToken"))
                .header("X-XSRF-TOKEN", "invalidCsrfToken");

        ResultActions result = mockMvc.perform(requestBuilder);

        // then

        // Cookie와 Header가 모두 존재하더라도 Header의 Token이
        // 유효한 마스킹된 CSRF Token이 아니므로 요청이 차단되며,
        // INVALID_CSRF_TOKEN 오류 응답이 반환되는지 검증
        result.andExpect(MockMvcResultMatchers.status().isForbidden())
                .andExpect(MockMvcResultMatchers.content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(MockMvcResultMatchers.content().encoding(StandardCharsets.UTF_8.name()))
                .andExpect(MockMvcResultMatchers.jsonPath("$.code").value("INVALID_CSRF_TOKEN"))
                .andExpect(MockMvcResultMatchers.jsonPath("$.message").value("CSRF Token이 유효하지 않습니다."))
                .andExpect(MockMvcResultMatchers.jsonPath("$.data").value(nullValue()))
                .andExpect(MockMvcResultMatchers.jsonPath("$.timestamp").value(fixedTime.toString()));
    }

    // 실제 CSRF Token 발급 API에서 반환한 Cookie와 마스킹된 Token을 활용하여 검증
    // 정상적인 Token을 전달하면 CSRF 검증을 통과하고 사용자 인증 단계까지 진행되는지 확인
    @Test
    @DisplayName("실제로 발급받은 CSRF Cookie와 마스킹된 Token을 전달하면 CSRF 검증을 통과해야 한다.")
    void accessCsrfProtectedEndpointWithValidCsrfToken() throws Exception {

        // given
        String url = "/api/v1/auth/csrf";

        // CSRF 검증에 필요한 Cookie와 마스킹된 Token을 확보하기 위해 발급 API 호출
        MockHttpServletRequestBuilder requestBuilder = MockMvcRequestBuilders.get(url);
        ResultActions result = mockMvc.perform(requestBuilder);

        // CSRF Token 발급 성공 여부를 확인하고 실제 요청 처리 결과 조회
        // andReturn(): 요청 및 응답 정보를 포함하는 MvcResult 객체 반환
        result.andExpect(MockMvcResultMatchers.status().isOk());
        MvcResult mvcResult = result.andReturn();

        // getCookie(): HTTP 응답에서 지정한 이름의 Cookie 객체 조회
        // getContentAsString(): HTTP 응답 Body를 문자열로 조회
        Cookie csrfCookie = mvcResult.getResponse().getCookie("XSRF-TOKEN");
        String responseBody = mvcResult.getResponse().getContentAsString();

        // JSON 응답 문자열을 JsonNode 객체로 변환하여 내부 필드에 접근
        JsonNode jsonNode = jsonMapper.readTree(responseBody);

        // 응답 Body의 data 객체에서 token 필드를 조회하고 문자열 값 추출
        // Cookie에 저장된 원본 Token이 아닌 클라이언트 전달용 마스킹된 Token을 사용
        String csrfToken = jsonNode.get("data").get("token").stringValue();

        // when

        // 실제 발급받은 Cookie를 CSRF 검증 기준값으로 전달하고,
        // 응답 Body에서 추출한 마스킹된 Token을 검증용 Header에 포함하여 로그인 요청
        MockHttpServletRequestBuilder loginRequestBuilder = MockMvcRequestBuilders.post("/api/v1/auth/login")
                .cookie(csrfCookie)
                .header("X-XSRF-TOKEN", csrfToken);

        ResultActions loginResult = mockMvc.perform(loginRequestBuilder);

        // then

        // Spring Security가 Header의 Token을 마스킹 해제한 후 Cookie의 원본 Token과 비교,
        // 두 값이 일치하면 CSRF 검증을 통과하여 사용자 인증 단계로 진행
        // 현재 로그인 API는 인증 면제 대상이 아니므로 403이 아닌 401 응답이 반환되는지 검증
        loginResult.andExpect(MockMvcResultMatchers.status().isUnauthorized())
                .andExpect(MockMvcResultMatchers.content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(MockMvcResultMatchers.content().encoding(StandardCharsets.UTF_8.name()))
                .andExpect(MockMvcResultMatchers.jsonPath("$.code").value("UNAUTHORIZED"))
                .andExpect(MockMvcResultMatchers.jsonPath("$.message").value("인증이 필요한 요청입니다."))
                .andExpect(MockMvcResultMatchers.jsonPath("$.data").value(nullValue()))
                .andExpect(MockMvcResultMatchers.jsonPath("$.timestamp").value(fixedTime.toString()));
    }

    // 서로 다른 요청에서 발급받은 CSRF Cookie와 마스킹된 Token을 조합하여 검증
    // 정상적으로 마스킹된 Token이라도 원본 Token과 불일치하면 CSRF 전용 오류 응답 반환
    @Test
    @DisplayName("정상적으로 마스킹된 CSRF Token이라도 Cookie의 원본 Token과 일치하지 않으면 403 응답을 반환해야 한다.")
    void accessCsrfProtectedEndpointWithMismatchedCsrfToken() throws Exception {

        // given
        String url = "/api/v1/auth/csrf";

        // 첫 번째 CSRF Token 발급 요청 및 Cookie 추출
        MvcResult firstResult = mockMvc.perform(MockMvcRequestBuilders.get(url))
                .andExpect(MockMvcResultMatchers.status().isOk())
                .andReturn();

        Cookie firstCsrfCookie = firstResult.getResponse().getCookie("XSRF-TOKEN");

        // 기존 Cookie를 전달하지 않고 두 번째 발급 요청을 수행하여
        // 첫 번째 Token과 독립적인 새로운 CSRF Token 생성
        MvcResult secondResult = mockMvc.perform(MockMvcRequestBuilders.get(url))
                .andExpect(MockMvcResultMatchers.status().isOk())
                .andReturn();

        String responseBody = secondResult.getResponse().getContentAsString();
        JsonNode jsonNode = jsonMapper.readTree(responseBody);

        String secondCsrfToken = jsonNode.get("data").get("token").stringValue();

        // when

        // 첫 번째 응답의 Cookie와 두 번째 응답의 마스킹된 Token을 함께 전달
        MockHttpServletRequestBuilder loginRequestBuilder = MockMvcRequestBuilders.post("/api/v1/auth/login")
                .cookie(firstCsrfCookie)
                .header("X-XSRF-TOKEN", secondCsrfToken);

        ResultActions loginResult = mockMvc.perform(loginRequestBuilder);

        // then

        // Header의 Token을 정상적으로 마스킹 해제하더라도
        // Cookie의 원본 Token과 일치하지 않으므로 CSRF 검증 실패,
        // INVALID_CSRF_TOKEN 오류 응답이 반환되는지 검증
        loginResult.andExpect(MockMvcResultMatchers.status().isForbidden())
                .andExpect(MockMvcResultMatchers.content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(MockMvcResultMatchers.content().encoding(StandardCharsets.UTF_8.name()))
                .andExpect(MockMvcResultMatchers.jsonPath("$.code").value("INVALID_CSRF_TOKEN"))
                .andExpect(MockMvcResultMatchers.jsonPath("$.message").value("CSRF Token이 유효하지 않습니다."))
                .andExpect(MockMvcResultMatchers.jsonPath("$.data").value(nullValue()))
                .andExpect(MockMvcResultMatchers.jsonPath("$.timestamp").value(fixedTime.toString()));
    }

    // 기존 CSRF Cookie를 포함하여 발급 API를 다시 호출하는 상황 검증
    // 원본 Token은 재사용하고 새롭게 마스킹된 Token을 반환하는지 확인
    @Test
    @DisplayName("기존 CSRF Cookie가 존재하면 원본 Token을 재사용해야 한다.")
    void reuseExistingCsrfToken() throws Exception {

        // given
        String url = "/api/v1/auth/csrf";

        MvcResult firstResult = mockMvc.perform(MockMvcRequestBuilders.get(url))
                .andExpect(MockMvcResultMatchers.status().isOk())
                .andReturn();

        Cookie csrfCookie = firstResult.getResponse().getCookie("XSRF-TOKEN");

        JsonNode firstJsonNode = jsonMapper.readTree(
                firstResult.getResponse().getContentAsString());

        String firstCsrfToken = firstJsonNode.get("data").get("token").stringValue();

        // when

        // 최초 발급받은 CSRF Cookie를 포함하여 발급 API 재호출
        MockHttpServletRequestBuilder requestBuilder = MockMvcRequestBuilders.get(url)
                .cookie(csrfCookie);

        ResultActions result = mockMvc.perform(requestBuilder);

        // then

        // 기존 원본 Token을 재사용하므로 새로운 CSRF Cookie를 발급하지 않는지 검증
        result.andExpect(MockMvcResultMatchers.status().isOk())
                .andExpect(MockMvcResultMatchers.cookie().doesNotExist("XSRF-TOKEN"))
                .andExpect(MockMvcResultMatchers.jsonPath("$.data.token").isString())
                .andExpect(MockMvcResultMatchers.jsonPath("$.data.token").isNotEmpty());

        MvcResult secondResult = result.andReturn();

        JsonNode secondJsonNode = jsonMapper.readTree(
                secondResult.getResponse().getContentAsString());

        String secondCsrfToken = secondJsonNode.get("data").get("token").stringValue();

        // 동일한 원본 Token을 사용하더라도 마스킹에 사용되는 난수가 달라지므로,
        // 응답 Body에 포함된 두 마스킹 Token의 값이 서로 다른지 검증
        assertThat(secondCsrfToken).isNotEqualTo(firstCsrfToken);

        // 기존 Cookie와 두 번째 응답에서 반환받은 마스킹된 Token을 함께 전달하여,
        // 새롭게 마스킹된 Token이 기존 원본 Token을 기반으로 생성되었는지 검증
        MockHttpServletRequestBuilder loginRequestBuilder = MockMvcRequestBuilders.post("/api/v1/auth/login")
                .cookie(csrfCookie)
                .header("X-XSRF-TOKEN", secondCsrfToken);

        // CSRF 검증을 통과하고 사용자 인증 단계에서 401 응답이 반환되는지 확인
        mockMvc.perform(loginRequestBuilder)
                .andExpect(MockMvcResultMatchers.status().isUnauthorized())
                .andExpect(MockMvcResultMatchers.jsonPath("$.code").value("UNAUTHORIZED"));
    }

    // 인증된 사용자가 CSRF Token 없이 일반 보호 경로에 POST 요청하는 상황 검증
    // 일반 도메인 API는 CSRF 검증 대상에서 제외되어 정상적으로 접근할 수 있는지 확인
    @Test
    @WithMockUser
    @DisplayName("인증된 사용자는 CSRF Token 없이 일반 보호 경로에 POST 요청할 수 있어야 한다.")
    void accessProtectedEndpointWithAuthenticationAndWithoutCsrf() throws Exception {

        // given
        String url = "/test/security/protected";

        // when
        // 인증된 사용자 상태에서 CSRF Cookie 및 Header 없이 POST 요청
        MockHttpServletRequestBuilder requestBuilder = MockMvcRequestBuilders.post(url);
        ResultActions result = mockMvc.perform(requestBuilder);

        // then
        // CSRF 검증에 의해 차단되지 않고 Security 필터를 통과하여,
        // 테스트 전용 Controller의 POST 요청 처리 메서드가 실행되는지 검증
        result.andExpect(MockMvcResultMatchers.status().isOk())
                .andExpect(MockMvcResultMatchers.content().contentTypeCompatibleWith(MediaType.TEXT_PLAIN))
                .andExpect(MockMvcResultMatchers.content().string("success"))
                .andExpect(MockMvcResultMatchers.handler().handlerType(SecurityTestController.class))
                .andExpect(MockMvcResultMatchers.handler().methodName("postProtectedResource"));
    }

    // Cookie 기반 CSRF Token 저장 방식에서 HTTP Session이 생성되지 않는지 검증
    // CSRF Cookie 발급과 HTTP Session 미사용 정책이 함께 유지되는지 확인
    @Test
    @DisplayName("CSRF Token 발급 시 HTTP Session이 생성되지 않아야 한다.")
    void issueCsrfTokenWithoutHttpSession() throws Exception {

        // given
        String url = "/api/v1/auth/csrf";

        // when
        MockHttpServletRequestBuilder requestBuilder = MockMvcRequestBuilders.get(url);
        ResultActions result = mockMvc.perform(requestBuilder);

        // then
        // CSRF Cookie는 정상적으로 발급되지만,
        // HTTP Session 식별자인 JSESSIONID Cookie는 반환되지 않는지 검증
        result.andExpect(MockMvcResultMatchers.status().isOk())
                .andExpect(MockMvcResultMatchers.cookie().exists("XSRF-TOKEN"))
                .andExpect(MockMvcResultMatchers.cookie().doesNotExist("JSESSIONID"));

        MvcResult mvcResult = result.andReturn();

        // getSession(false): 기존 HTTP Session이 존재하면 반환하고,
        // 존재하지 않으면 새로운 Session을 생성하지 않고 null 반환
        // CSRF Token 발급 과정에서 실제 HTTP Session이 생성되지 않았는지 검증
        assertThat(mvcResult.getRequest().getSession(false)).isNull();
    }
}
