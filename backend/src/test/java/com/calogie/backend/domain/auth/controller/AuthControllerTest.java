package com.calogie.backend.domain.auth.controller;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.result.MockMvcResultMatchers;

import com.calogie.backend.domain.auth.dto.request.SignupRequestDto;
import com.calogie.backend.domain.auth.dto.response.SignupResponseDto;
import com.calogie.backend.domain.auth.service.AuthService;
import com.calogie.backend.domain.user.code.UserErrorCode;
import com.calogie.backend.domain.user.exception.UserException;
import com.calogie.backend.global.response.ApiResponseFactory;

import tools.jackson.databind.json.JsonMapper;

@WebMvcTest(AuthController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(ApiResponseFactory.class)
public class AuthControllerTest {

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

    // 유효한 회원가입 요청이 전달되었을 때 정상 응답 반환 여부 검증
    // HTTP 201 상태 코드와 회원가입 성공 응답 및 회원 ID를 확인
    @Test
    @DisplayName("유효한 회원가입 요청 시 201 상태 코드와 회원 ID를 반환한다.")
    void signupSuccess() throws Exception {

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

                // timestamp 필드의 존재 여부와 문자열 타입 검증
                // 고정 Clock의 UTC 시각 및 초 미만 정밀도가 JSON 응답에 유지되는지 확인
                .andExpect(MockMvcResultMatchers.jsonPath("$.timestamp").isString())
                .andExpect(MockMvcResultMatchers.jsonPath("$.timestamp").value(fixedTime.toString()));

        verify(authService, times(1)).signup(requestDto);
    }

    // 닉네임이 빈 문자열인 회원가입 요청의 유효성 검증 실패 여부 확인
    // HTTP 400 오류 응답이 반환되고 AuthService가 호출되지 않는지 검증
    @Test
    @DisplayName("닉네임이 빈 문자열이면 400 상태 코드와 유효성 검증 오류를 반환한다.")
    void signupInvalidNickname() throws Exception {

        // given
        SignupRequestDto requestDto = new SignupRequestDto(
                "",
                "test2@example.com",
                "Test1234!");

        String requestBody = jsonMapper.writeValueAsString(requestDto);

        // when
        String url = "/api/v1/auth/signup";

        MockHttpServletRequestBuilder requestBuilder = MockMvcRequestBuilders.post(url)
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody);
        ResultActions result = mockMvc.perform(requestBuilder);

        // then
        result.andExpect(MockMvcResultMatchers.status().isBadRequest())
                .andExpect(MockMvcResultMatchers.content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(MockMvcResultMatchers.jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(MockMvcResultMatchers.jsonPath("$.message").value("잘못된 요청입니다."))
                .andExpect(MockMvcResultMatchers.jsonPath("$.data").value(hasSize(1)))
                .andExpect(MockMvcResultMatchers.jsonPath("$.data[0].field").value("nickname"))
                .andExpect(MockMvcResultMatchers.jsonPath("$.data[0].message").value("닉네임을 입력해주세요."))
                .andExpect(MockMvcResultMatchers.jsonPath("$.timestamp").isString())
                .andExpect(MockMvcResultMatchers.jsonPath("$.timestamp").value(fixedTime.toString()));

        verifyNoInteractions(authService);
    }

    // 이메일 형식이 올바르지 않은 회원가입 요청의 유효성 검증 실패 여부 확인
    // HTTP 400 오류 응답이 반환되고 AuthService가 호출되지 않는지 검증
    @Test
    @DisplayName("이메일 형식이 올바르지 않으면 400 상태 코드와 유효성 검증 오류를 반환한다.")
    void signupInvalidEmail() throws Exception {

        // given

        SignupRequestDto requestDto = new SignupRequestDto(
                "테스트유저",
                "error-user",
                "Test1234!");

        String requestBody = jsonMapper.writeValueAsString(requestDto);

        // when
        String url = "/api/v1/auth/signup";

        MockHttpServletRequestBuilder requestBuilder = MockMvcRequestBuilders.post(url)
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody);
        ResultActions result = mockMvc.perform(requestBuilder);

        // then

        result.andExpect(MockMvcResultMatchers.status().isBadRequest())
                .andExpect(MockMvcResultMatchers.content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(MockMvcResultMatchers.jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(MockMvcResultMatchers.jsonPath("$.message").value("잘못된 요청입니다."))
                .andExpect(MockMvcResultMatchers.jsonPath("$.data").value(hasSize(1)))
                .andExpect(MockMvcResultMatchers.jsonPath("$.data[0].field").value("email"))
                .andExpect(MockMvcResultMatchers.jsonPath("$.data[0].message").value("이메일 형식이 올바르지 않습니다."))
                .andExpect(MockMvcResultMatchers.jsonPath("$.timestamp").isString())
                .andExpect(MockMvcResultMatchers.jsonPath("$.timestamp").value(fixedTime.toString()));

        verifyNoInteractions(authService);
    }

    // 비밀번호 길이 및 구성 조건을 충족하지 못한 회원가입 요청 검증
    // HTTP 400 오류 응답과 비밀번호 유효성 검증 오류 및 AuthService 미호출 확인
    @Test
    @DisplayName("비밀번호 정책을 위반하면 400 상태 코드와 유효성 검증 오류를 반환한다.")
    void signupInvalidPassword() throws Exception {

        // given
        SignupRequestDto requestDto = new SignupRequestDto(
                "테스트유저",
                "test4@example.com",
                "123");

        String requestBody = jsonMapper.writeValueAsString(requestDto);

        // when
        String url = "/api/v1/auth/signup";

        MockHttpServletRequestBuilder requestBuilder = MockMvcRequestBuilders.post(url)
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody);
        ResultActions result = mockMvc.perform(requestBuilder);

        // then
        result.andExpect(MockMvcResultMatchers.status().isBadRequest())
                .andExpect(MockMvcResultMatchers.content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(MockMvcResultMatchers.jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(MockMvcResultMatchers.jsonPath("$.message").value("잘못된 요청입니다."))
                .andExpect(MockMvcResultMatchers.jsonPath("$.data").value(hasSize(2)))
                .andExpect(MockMvcResultMatchers.jsonPath("$.data[*].field")
                        .value(containsInAnyOrder("password", "password")))
                .andExpect(MockMvcResultMatchers.jsonPath("$.data[*].message")
                        .value(containsInAnyOrder(
                                "비밀번호는 8 ~ 64자로 입력해 주세요.",
                                "비밀번호는 영문, 숫자, 허용된 특수문자만 사용할 수 있으며, 각각 1자 이상 포함해야 합니다. (허용 특수문자: ! @ # * ( ) ? .)")))
                .andExpect(MockMvcResultMatchers.jsonPath("$.timestamp").isString())
                .andExpect(MockMvcResultMatchers.jsonPath("$.timestamp").value(fixedTime.toString()));

        verifyNoInteractions(authService);
    }

    // 이메일 중복 비즈니스 예외 발생 시 HTTP 오류 응답 반환 여부 검증
    // HTTP 409 상태 코드와 이메일 중복 오류 코드 및 메시지를 확인
    @Test
    @DisplayName("이미 사용 중인 이메일로 회원가입하면 409 상태 코드를 반환한다.")
    void signupDuplicateEmail() throws Exception {

        // given
        SignupRequestDto requestDto = new SignupRequestDto(
                "테스트유저",
                "test5@example.com",
                "Test1234!");

        when(authService.signup(requestDto)).thenThrow(new UserException(UserErrorCode.EMAIL_ALREADY_EXISTS));

        String requestBody = jsonMapper.writeValueAsString(requestDto);

        // when
        String url = "/api/v1/auth/signup";

        MockHttpServletRequestBuilder requestBuilder = MockMvcRequestBuilders.post(url)
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody);
        ResultActions result = mockMvc.perform(requestBuilder);

        // then
        result.andExpect(MockMvcResultMatchers.status().isConflict())
                .andExpect(MockMvcResultMatchers.content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(MockMvcResultMatchers.jsonPath("$.code").value("EMAIL_ALREADY_EXISTS"))
                .andExpect(MockMvcResultMatchers.jsonPath("$.message").value("이미 사용 중인 이메일입니다."))
                .andExpect(MockMvcResultMatchers.jsonPath("$.data").value(nullValue()))
                .andExpect(MockMvcResultMatchers.jsonPath("$.timestamp").isString())
                .andExpect(MockMvcResultMatchers.jsonPath("$.timestamp").value(fixedTime.toString()));

        verify(authService, times(1)).signup(requestDto);
    }

    // 닉네임 중복 비즈니스 예외 발생 시 HTTP 오류 응답 반환 여부 검증
    // HTTP 409 상태 코드와 닉네임 중복 오류 코드 및 메시지를 확인
    @Test
    @DisplayName("이미 사용 중인 닉네임으로 회원가입하면 409 상태 코드를 반환한다.")
    void signupDuplicateNickname() throws Exception {

        // given
        SignupRequestDto requestDto = new SignupRequestDto(
                "테스트유저",
                "test6@example.com",
                "Test1234!");

        when(authService.signup(requestDto)).thenThrow(new UserException(UserErrorCode.NICKNAME_ALREADY_EXISTS));

        String requestBody = jsonMapper.writeValueAsString(requestDto);

        // when
        String url = "/api/v1/auth/signup";

        MockHttpServletRequestBuilder requestBuilder = MockMvcRequestBuilders.post(url)
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody);
        ResultActions result = mockMvc.perform(requestBuilder);

        // then
        result.andExpect(MockMvcResultMatchers.status().isConflict())
                .andExpect(MockMvcResultMatchers.content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(MockMvcResultMatchers.jsonPath("$.code").value("NICKNAME_ALREADY_EXISTS"))
                .andExpect(MockMvcResultMatchers.jsonPath("$.message").value("이미 사용 중인 닉네임입니다."))
                .andExpect(MockMvcResultMatchers.jsonPath("$.data").value(nullValue()))
                .andExpect(MockMvcResultMatchers.jsonPath("$.timestamp").isString())
                .andExpect(MockMvcResultMatchers.jsonPath("$.timestamp").value(fixedTime.toString()));

        verify(authService, times(1)).signup(requestDto);
    }

    // 허용된 특수문자를 포함한 회원가입 요청의 정상 처리 여부 검증
    // 각 특수문자에 대해 HTTP 201 응답 반환 및 AuthService 호출 여부를 확인
    @ParameterizedTest
    @ValueSource(strings = { "!", "@", "#", "*", "(", ")", "?", "." })
    @DisplayName("허용된 특수문자를 포함한 비밀번호로 회원가입하면 201 상태 코드를 반환한다.")
    void signupWithAllowedSpecialCharacter(String specialCharacter) throws Exception {

        // given
        SignupRequestDto requestDto = new SignupRequestDto(
                "테스트유저",
                "test7@example.com",
                "Test1234" + specialCharacter);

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

    // 허용되지 않은 특수문자를 포함한 회원가입 요청의 유효성 검증 실패 확인
    // HTTP 400 응답 및 AuthService가 호출되지 않는지 검증
    @ParameterizedTest
    @ValueSource(strings = {
            "\"", "$", "%", "&", "'", "+", ",", "-",
            "/", ":", ";", "<", "=", ">", "[", "\\",
            "]", "^", "_", "`", "{", "|", "}", "~"
    })
    @DisplayName("허용되지 않은 특수문자를 포함한 비밀번호로 회원가입하면 400 상태 코드를 반환한다.")
    void signupWithDisallowedSpecialCharacter(String specialCharacter) throws Exception {

        // given
        SignupRequestDto requestDto = new SignupRequestDto(
                "테스트유저",
                "test8@example.com",
                "Test1234!" + specialCharacter);

        String requestBody = jsonMapper.writeValueAsString(requestDto);

        // when
        String url = "/api/v1/auth/signup";

        MockHttpServletRequestBuilder requestBuilder = MockMvcRequestBuilders.post(url)
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody);
        ResultActions result = mockMvc.perform(requestBuilder);

        // then
        result.andExpect(MockMvcResultMatchers.status().isBadRequest())
                .andExpect(MockMvcResultMatchers.content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(MockMvcResultMatchers.jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(MockMvcResultMatchers.jsonPath("$.message").value("잘못된 요청입니다."))
                .andExpect(MockMvcResultMatchers.jsonPath("$.data").value(hasSize(1)))
                .andExpect(MockMvcResultMatchers.jsonPath("$.data[0].field").value("password"))
                .andExpect(MockMvcResultMatchers.jsonPath("$.data[0].message")
                        .value(
                                "비밀번호는 영문, 숫자, 허용된 특수문자만 사용할 수 있으며, 각각 1자 이상 포함해야 합니다. (허용 특수문자: ! @ # * ( ) ? .)"))
                .andExpect(MockMvcResultMatchers.jsonPath("$.timestamp").isString())
                .andExpect(MockMvcResultMatchers.jsonPath("$.timestamp").value(fixedTime.toString()));

        verifyNoInteractions(authService);
    }

}
