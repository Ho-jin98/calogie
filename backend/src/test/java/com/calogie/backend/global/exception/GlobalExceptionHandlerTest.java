package com.calogie.backend.global.exception;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.context.support.DefaultMessageSourceResolvable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.result.MockMvcResultMatchers;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.method.annotation.HandlerMethodValidationException;

import com.calogie.backend.global.fixture.TestController;
import com.calogie.backend.global.response.ApiResponse;
import com.calogie.backend.global.response.ApiResponseFactory;
import com.calogie.backend.global.response.ValidationErrorResponse;

// GlobalExceptionHandler의 공통 예외 처리 정책을 검증하는 테스트 클래스.
// MockMvc를 활용하여 실제 웹 서버나 DB 없이 독립적인 MVC 테스트 환경을 구성한다.
// 예외 발생 시 HTTP 상태코드, 공통 응답 구조 및 응답 헤더를 검증한다.

public class GlobalExceptionHandlerTest {

    // 실제 웹 서버를 실행하지 않고 Spring MVC의 요청 및 응답을 테스트
    private MockMvc mockMvc;

    // 응답 생성 시각 및 초 미만의 시간 정밀도를 검증하기 위한 고정 시각
    private final Instant fixedTime = Instant.parse("2026-12-15T08:00:00.123456789Z");

    // 실제 시스템 시각에 의존하지 않는 UTC 기반 고정 Clock 생성
    private final Clock fixedClock = Clock.fixed(fixedTime, ZoneOffset.UTC);

    // 고정 Clock을 사용하는 실제 Factory를 생성하여 공통 오류 응답 구성
    private final ApiResponseFactory apiResponseFactory = new ApiResponseFactory(fixedClock);

    // 각 테스트 메서드 실행 전에 MockMvc 환경 구성
    @BeforeEach
    void setUp() {

        // 테스트용 컨트롤러와 실제 예외 처리기를 등록하여 독립적인 MVC 테스트 환경 구성
        mockMvc = MockMvcBuilders.standaloneSetup(new TestController())
                .setControllerAdvice(new GlobalExceptionHandler(apiResponseFactory))
                .build();

    }

    // 테스트용 컨트롤러에서 UserException을 직접 발생시킨다.
    // 도메인 ErrorCode에 정의된 HTTP 상태코드와 오류 메시지가
    // 공통 오류 응답 형식으로 정상적으로 반환되는지 검증한다.
    @Test
    @DisplayName("유저 정보를 찾을 수 없음")
    void userNotFound() throws Exception {

        // given: 테스트에 필요한 조건 설정
        String url = "/test/business-exception";

        // when: 요청 생성 및 실행
        MockHttpServletRequestBuilder request = MockMvcRequestBuilders.get(url);

        // perform(): 요청 실행 후 응답을 검증할 수 있는 ResultActions 반환
        ResultActions result = mockMvc.perform(request);

        // then: 실제 응답 결과가 기대한 결과와 일치하는지 검증
        result.andExpect(MockMvcResultMatchers.status().isNotFound())
                .andExpect(MockMvcResultMatchers.jsonPath("$.code").value("USER_NOT_FOUND"))
                .andExpect(MockMvcResultMatchers.jsonPath("$.message").value("사용자를 찾을 수 없습니다."));

        // hasJsonPath(): 값이 null이어도 JSON 필드가 존재하는지 검증
        // nullValue(): 해당 필드의 값이 실제로 null인지 검증
        result.andExpect(MockMvcResultMatchers.jsonPath("$.data").hasJsonPath())
                .andExpect(MockMvcResultMatchers.jsonPath("$.data").value(nullValue()));

        // timestamp 필드의 존재 여부와 문자열 타입 검증
        // 고정 Clock의 UTC 시각 및 초 미만 정밀도가 JSON 응답에 유지되는지 확인
        result.andExpect(MockMvcResultMatchers.jsonPath("$.timestamp").exists())
                .andExpect(MockMvcResultMatchers.jsonPath("$.timestamp").isString())
                .andExpect(MockMvcResultMatchers.jsonPath("$.timestamp").value(fixedTime.toString()));
    }

    // 별도의 예외 처리 메서드가 지정되지 않은 RuntimeException을 발생시킨다.
    // 실제 예외의 상세 메시지를 노출하지 않고
    // 500 상태코드와 공통 서버 내부 오류 응답을 반환하는지 검증한다.
    @Test
    @DisplayName("일반 예외 발생 시 서버 내부 오류 반환")
    void generalException() throws Exception {

        // given
        String url = "/test/general-exception";

        // when
        MockHttpServletRequestBuilder request = MockMvcRequestBuilders.get(url);

        ResultActions result = mockMvc.perform(request);

        // then
        // 실제 예외의 상세 메시지가 아닌 공통 오류 응답이 반환되는지 검증
        result.andExpect(MockMvcResultMatchers.status().isInternalServerError())
                .andExpect(MockMvcResultMatchers.jsonPath("$.code").value("INTERNAL_SERVER_ERROR"))
                .andExpect(MockMvcResultMatchers.jsonPath("$.message").value("서버 내부 오류가 발생했습니다."))
                .andExpect(MockMvcResultMatchers.jsonPath("$.data").hasJsonPath())
                .andExpect(MockMvcResultMatchers.jsonPath("$.data").value(nullValue()))
                .andExpect(MockMvcResultMatchers.jsonPath("$.timestamp").exists())
                .andExpect(MockMvcResultMatchers.jsonPath("$.timestamp").isString())
                .andExpect(MockMvcResultMatchers.jsonPath("$.timestamp").value(fixedTime.toString()));
    }

    // JSON 필드 사이의 쉼표를 누락하여 JSON 파싱 오류를 유도한다.
    // HttpMessageNotReadableException 발생 시
    // 400 상태코드와 INVALID_REQUEST 오류 응답을 반환하는지 검증한다.
    @Test
    @DisplayName("JSON 문법 오류 발생 시 잘못된 요청 응답 반환")
    void invalidJsonSyntax() throws Exception {

        // given
        String url = "/test/request-body";

        // 쉼표를 의도적으로 누락하여 JSON 역직렬화 과정에서 예외 발생 유도
        String json = """
                {
                    "name": "홍길동"
                    "age": 20
                }
                """;

        // when
        // post(): POST 요청 객체 생성
        // contentType(): 요청 Body의 미디어 타입 지정
        // content(): 요청 Body에 전달할 데이터 설정
        MockHttpServletRequestBuilder request = MockMvcRequestBuilders.post(url)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json);

        ResultActions result = mockMvc.perform(request);

        // then
        result.andExpect(MockMvcResultMatchers.status().isBadRequest())
                .andExpect(MockMvcResultMatchers.jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(MockMvcResultMatchers.jsonPath("$.message").value("잘못된 요청입니다."))
                .andExpect(MockMvcResultMatchers.jsonPath("$.data").hasJsonPath())
                .andExpect(MockMvcResultMatchers.jsonPath("$.data").value(nullValue()))
                .andExpect(MockMvcResultMatchers.jsonPath("$.timestamp").exists())
                .andExpect(MockMvcResultMatchers.jsonPath("$.timestamp").isString())
                .andExpect(MockMvcResultMatchers.jsonPath("$.timestamp").value(fixedTime.toString()));

    }

    // Integer 타입의 DTO 필드에 정수로 변환할 수 없는 문자열을 전달한다.
    // 역직렬화 과정에서 HttpMessageNotReadableException 발생을 유도하고
    // 400 상태코드와 INVALID_REQUEST 오류 응답을 반환하는지 검증한다.
    @Test
    @DisplayName("요청 Body 필드 타입 불일치 시 잘못된 요청 응답 반환")
    void invalidRequestBodyType() throws Exception {

        // given
        String url = "/test/request-body";

        // JSON 문법은 정상이나 age에 Integer로 변환할 수 없는 문자열을 전달하여 예외 발생 유도
        String json = """
                {
                    "name": "홍길동",
                    "age": "스무살"
                }
                """;

        // when
        MockHttpServletRequestBuilder request = MockMvcRequestBuilders.post(url)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json);

        ResultActions result = mockMvc.perform(request);

        // then
        result.andExpect(MockMvcResultMatchers.status().isBadRequest())
                .andExpect(MockMvcResultMatchers.jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(MockMvcResultMatchers.jsonPath("$.message").value("잘못된 요청입니다."))
                .andExpect(MockMvcResultMatchers.jsonPath("$.data").hasJsonPath())
                .andExpect(MockMvcResultMatchers.jsonPath("$.data").value(nullValue()))
                .andExpect(MockMvcResultMatchers.jsonPath("$.timestamp").exists())
                .andExpect(MockMvcResultMatchers.jsonPath("$.timestamp").isString())
                .andExpect(MockMvcResultMatchers.jsonPath("$.timestamp").value(fixedTime.toString()));
    }

    // GET으로 매핑된 API에 POST 요청을 보내 HttpRequestMethodNotSupportedException 발생을 유도한다.
    // 405 상태코드와 METHOD_NOT_ALLOWED 오류 응답을 검증하며,
    // 서버가 지원하는 HTTP Method가 Allow 응답 헤더에 유지되는지 확인한다.
    @Test
    @DisplayName("지원하지 않는 HTTP 메서드 요청 시 405 응답 반환")
    void methodNotAllowed() throws Exception {

        // given
        String url = "/test/business-exception";

        // when
        MockHttpServletRequestBuilder request = MockMvcRequestBuilders.post(url);

        ResultActions result = mockMvc.perform(request);

        // then
        result.andExpect(MockMvcResultMatchers.status().isMethodNotAllowed())
                .andExpect(MockMvcResultMatchers.jsonPath("$.code").value("METHOD_NOT_ALLOWED"))
                .andExpect(MockMvcResultMatchers.jsonPath("$.message").value("지원하지 않는 HTTP 메서드입니다."))
                .andExpect(MockMvcResultMatchers.jsonPath("$.data").hasJsonPath())
                .andExpect(MockMvcResultMatchers.jsonPath("$.data").value(nullValue()))
                .andExpect(MockMvcResultMatchers.jsonPath("$.timestamp").exists())
                .andExpect(MockMvcResultMatchers.jsonPath("$.timestamp").isString())
                .andExpect(MockMvcResultMatchers.jsonPath("$.timestamp").value(fixedTime.toString()))
                .andExpect(MockMvcResultMatchers.header().string("Content-Type",
                        containsString("application/json")))
                .andExpect(MockMvcResultMatchers.header().exists("Allow"))
                .andExpect(MockMvcResultMatchers.header().string("Allow", containsString("GET")));
    }

    // DTO를 전달받는 API에 text/plain 형식의 Body를 전송하여 HttpMediaTypeNotSupportedException
    // 발생을 유도한다.
    // 415 상태코드와 UNSUPPORTED_MEDIA_TYPE 오류 응답을 검증하며,
    // 서버가 지원하는 미디어 타입이 Accept 응답 헤더에 유지되는지 확인한다.
    @Test
    @DisplayName("지원하지 않는 Content-Type 요청 시 415 응답 반환")
    void unsupportedMediaType() throws Exception {

        // given
        String url = "/test/request-body";

        String body = "Hello World";

        // when
        MockHttpServletRequestBuilder request = MockMvcRequestBuilders.post(url)
                .contentType(MediaType.TEXT_PLAIN)
                .content(body);

        ResultActions result = mockMvc.perform(request);

        // then
        result.andExpect(MockMvcResultMatchers.status().isUnsupportedMediaType())
                .andExpect(MockMvcResultMatchers.jsonPath("$.code").value("UNSUPPORTED_MEDIA_TYPE"))
                .andExpect(MockMvcResultMatchers.jsonPath("$.message").value("지원하지 않는 Content-Type 입니다."))
                .andExpect(MockMvcResultMatchers.jsonPath("$.data").hasJsonPath())
                .andExpect(MockMvcResultMatchers.jsonPath("$.data").value(nullValue()))
                .andExpect(MockMvcResultMatchers.jsonPath("$.timestamp").exists())
                .andExpect(MockMvcResultMatchers.jsonPath("$.timestamp").isString())
                .andExpect(MockMvcResultMatchers.jsonPath("$.timestamp").value(fixedTime.toString()))
                .andExpect(MockMvcResultMatchers.header().exists(HttpHeaders.ACCEPT))
                .andExpect(
                        MockMvcResultMatchers.header().string(HttpHeaders.ACCEPT, containsString("application/json")))
                .andExpect(MockMvcResultMatchers.header().string(HttpHeaders.CONTENT_TYPE,
                        containsString("application/json")));
    }

    // 필수 Query Parameter인 id를 전달하지 않고 GET 요청을 보낸다.
    // MissingServletRequestParameterException 발생을 유도하고
    // 400 상태코드와 INVALID_REQUEST 오류 응답을 반환하는지 검증한다.
    @Test
    @DisplayName("필수 Query Parameter 누락 시 400 응답 반환")
    void missingRequestParam() throws Exception {

        // given
        String url = "/test/request-param";

        // when
        MockHttpServletRequestBuilder request = MockMvcRequestBuilders.get(url);
        ResultActions result = mockMvc.perform(request);

        // then
        result.andExpect(MockMvcResultMatchers.status().isBadRequest())
                .andExpect(MockMvcResultMatchers.jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(MockMvcResultMatchers.jsonPath("$.message").value("잘못된 요청입니다."))
                .andExpect(MockMvcResultMatchers.jsonPath("$.data").hasJsonPath())
                .andExpect(MockMvcResultMatchers.jsonPath("$.data").value(nullValue()))
                .andExpect(MockMvcResultMatchers.jsonPath("$.timestamp").exists())
                .andExpect(MockMvcResultMatchers.jsonPath("$.timestamp").isString())
                .andExpect(MockMvcResultMatchers.jsonPath("$.timestamp").value(fixedTime.toString()));
    }

    // Long 타입의 Query Parameter에 숫자로 변환할 수 없는 문자열을 전달한다.
    // MethodArgumentTypeMismatchException 발생을 유도하고
    // 400 상태코드와 INVALID_REQUEST 오류 응답을 반환하는지 검증한다.
    @Test
    @DisplayName("Query Parameter 타입 불일치 시 400 응답 반환")
    void requestParamTypeMismatch() throws Exception {

        // given
        String url = "/test/request-param";
        String invalidId = "abc";

        // when

        // param() -> 요청 파라미터의 이름과 값 설정
        MockHttpServletRequestBuilder request = MockMvcRequestBuilders.get(url)
                .param("id", invalidId);
        ResultActions result = mockMvc.perform(request);

        // then
        result.andExpect(MockMvcResultMatchers.status().isBadRequest())
                .andExpect(MockMvcResultMatchers.jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(MockMvcResultMatchers.jsonPath("$.message").value("잘못된 요청입니다."))
                .andExpect(MockMvcResultMatchers.jsonPath("$.data").hasJsonPath())
                .andExpect(MockMvcResultMatchers.jsonPath("$.data").value(nullValue()))
                .andExpect(MockMvcResultMatchers.jsonPath("$.timestamp").exists())
                .andExpect(MockMvcResultMatchers.jsonPath("$.timestamp").isString())
                .andExpect(MockMvcResultMatchers.jsonPath("$.timestamp").value(fixedTime.toString()));
    }

    // 테스트용 컨트롤러에서 NoResourceFoundException을 직접 발생시킨다.
    // 404 상태코드와 RESOURCE_NOT_FOUND 오류 응답을 반환하는지 검증한다.
    // 실제 정적 리소스 탐색이 아닌 공통 예외 처리 동작을 검증하는 것이 목적이다.
    @Test
    @DisplayName("요청한 리소스를 찾을 수 없는 경우 404 응답 반환")
    void resourceNotFound() throws Exception {

        // given
        String url = "/test/resource-not-found";

        // when
        MockHttpServletRequestBuilder request = MockMvcRequestBuilders.get(url);
        ResultActions result = mockMvc.perform(request);

        // then
        result.andExpect(MockMvcResultMatchers.status().isNotFound())
                .andExpect(MockMvcResultMatchers.jsonPath("$.code").value("RESOURCE_NOT_FOUND"))
                .andExpect(MockMvcResultMatchers.jsonPath("$.message").value("요청한 리소스를 찾을 수 없습니다."))
                .andExpect(MockMvcResultMatchers.jsonPath("$.data").hasJsonPath())
                .andExpect(MockMvcResultMatchers.jsonPath("$.data").value(nullValue()))
                .andExpect(MockMvcResultMatchers.jsonPath("$.timestamp").exists())
                .andExpect(MockMvcResultMatchers.jsonPath("$.timestamp").isString())
                .andExpect(MockMvcResultMatchers.jsonPath("$.timestamp").value(fixedTime.toString()));
    }

    // DTO 필드에 유효성 검증 조건을 만족하지 않는 값을 전달한다.
    // MethodArgumentNotValidException 발생 시 400 상태코드와 상세 오류 목록을 검증한다.
    // 오류 목록의 순서에 의존하지 않고 필드별 오류 메시지를 확인한다.
    @Test
    @DisplayName("DTO 필드 유효성 검증 실패 시 상세 오류 응답 반환")
    void invalidDtoFields() throws Exception {

        // given
        String url = "/test/validation";

        String json = """
                {
                    "name": "",
                    "age": 0
                }
                """;

        // when
        MockHttpServletRequestBuilder request = MockMvcRequestBuilders.post(url)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json);
        ResultActions result = mockMvc.perform(request);

        // then

        // isArray(): JSON 데이터가 배열 타입인지 검증
        // hasSize(): 컬렉션의 요소 개수 검증
        // JSONPath 필터 [?(조건)]: 조건을 만족하는 배열 요소 추출
        // contains(): 컬렉션의 요소 값, 개수 및 순서 검증
        result.andExpect(MockMvcResultMatchers.status().isBadRequest())
                .andExpect(MockMvcResultMatchers.jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(MockMvcResultMatchers.jsonPath("$.message").value("잘못된 요청입니다."))
                .andExpect(MockMvcResultMatchers.jsonPath("$.data").isArray())
                .andExpect(MockMvcResultMatchers.jsonPath("$.data").value(hasSize(2)))
                .andExpect(MockMvcResultMatchers.jsonPath("$.data[?(@.field == 'name')].message")
                        .value(contains("이름은 필수입니다.")))
                .andExpect(MockMvcResultMatchers.jsonPath("$.data[?(@.field == 'age')].message")
                        .value(contains("나이는 1 이상이어야 합니다.")))
                .andExpect(MockMvcResultMatchers.jsonPath("$.timestamp").exists())
                .andExpect(MockMvcResultMatchers.jsonPath("$.timestamp").isString())
                .andExpect(MockMvcResultMatchers.jsonPath("$.timestamp").value(fixedTime.toString()));
    }

    // 시작일이 종료일보다 늦은 요청을 전달하여 객체 수준의 유효성 검증 실패를 유도한다.
    // MethodArgumentNotValidException 발생 시 400 상태코드와 상세 오류 응답을 검증한다.
    // ObjectError에 해당하는 오류의 field가 null로 반환되는지 확인한다.
    @Test
    @DisplayName("DTO 객체 유효성 검증 실패 시 상세 오류 응답 반환")
    void invalidDtoObject() throws Exception {

        // given
        String url = "/test/object-validation";
        String json = """
                {
                    "startDate": "2026-12-10",
                    "endDate": "2026-12-01"
                }
                """;

        // when
        MockHttpServletRequestBuilder request = MockMvcRequestBuilders.post(url)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json);
        ResultActions result = mockMvc.perform(request);

        // then
        result.andExpect(MockMvcResultMatchers.status().isBadRequest())
                .andExpect(MockMvcResultMatchers.jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(MockMvcResultMatchers.jsonPath("$.message").value("잘못된 요청입니다."))
                .andExpect(MockMvcResultMatchers.jsonPath("$.data").isArray())
                .andExpect(MockMvcResultMatchers.jsonPath("$.data").value(hasSize(1)))
                .andExpect(MockMvcResultMatchers.jsonPath("$.data[0].field").hasJsonPath())
                .andExpect(MockMvcResultMatchers.jsonPath("$.data[0].field").value(nullValue()))
                .andExpect(MockMvcResultMatchers.jsonPath("$.data[0].message").value("시작일은 종료일보다 늦을 수 없습니다."))
                .andExpect(MockMvcResultMatchers.jsonPath("$.timestamp").exists())
                .andExpect(MockMvcResultMatchers.jsonPath("$.timestamp").isString())
                .andExpect(MockMvcResultMatchers.jsonPath("$.timestamp").value(fixedTime.toString()));

    }

    // 메서드 매개변수에 제약 조건을 위반하는 값을 전달하여 유효성 검증 실패를 유도한다.
    // HandlerMethodValidationException 발생 시 400 상태코드와 상세 오류 응답을 검증한다.
    // 오류가 발생한 매개변수명과 유효성 검증 메시지가 올바르게 반환되는지 확인한다.
    @Test
    @DisplayName("메서드 매개변수 유효성 검증 실패 시 상세 오류 응답 반환")
    void invalidMethodParameter() throws Exception {

        // given
        String url = "/test/method-validation";

        // when
        MockHttpServletRequestBuilder request = MockMvcRequestBuilders.get(url)
                .param("page", "-1");
        ResultActions result = mockMvc.perform(request);

        // then
        result.andExpect(MockMvcResultMatchers.status().isBadRequest())
                .andExpect(MockMvcResultMatchers.jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(MockMvcResultMatchers.jsonPath("$.message").value("잘못된 요청입니다."))
                .andExpect(MockMvcResultMatchers.jsonPath("$.data").isArray())
                .andExpect(MockMvcResultMatchers.jsonPath("$.data").value(hasSize(1)))
                .andExpect(MockMvcResultMatchers.jsonPath("$.data[0].field").value("page"))
                .andExpect(MockMvcResultMatchers.jsonPath("$.data[0].message").value("페이지 번호는 0 이상이어야 합니다."))
                .andExpect(MockMvcResultMatchers.jsonPath("$.timestamp").exists())
                .andExpect(MockMvcResultMatchers.jsonPath("$.timestamp").isString())
                .andExpect(MockMvcResultMatchers.jsonPath("$.timestamp").value(fixedTime.toString()));

    }

    // 메서드 수준 유효성 검증에서 DTO의 필드 및 객체 수준 오류를 동시에 발생시킨다.
    // HandlerMethodValidationException 발생 시 400 상태코드와 상세 오류 목록을 검증한다.
    // FieldError와 ObjectError가 각각 올바른 필드명과 메시지로 반환되는지 확인한다.
    @Test
    @DisplayName("메서드 수준 DTO 유효성 검증 실패 시 상세 오류 응답 반환")
    void invalidMethodDto() throws Exception {

        // given
        String url = "/test/method-validation-dto";
        String json = """
                {
                    "startDate": "2026-12-10",
                    "endDate": "2026-12-01",
                    "page": -1
                }
                """;

        // when
        MockHttpServletRequestBuilder request = MockMvcRequestBuilders.post(url)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json)
                .param("size", "10");

        ResultActions result = mockMvc.perform(request);

        // then
        result.andExpect(MockMvcResultMatchers.status().isBadRequest())
                .andExpect(MockMvcResultMatchers.jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(MockMvcResultMatchers.jsonPath("$.message").value("잘못된 요청입니다."))
                .andExpect(MockMvcResultMatchers.jsonPath("$.data").isArray())
                .andExpect(MockMvcResultMatchers.jsonPath("$.data").value(hasSize(2)))
                .andExpect(MockMvcResultMatchers.jsonPath("$.data[?(@.field == 'page')].message")
                        .value(contains("페이지 번호는 0 이상이어야 합니다.")))
                .andExpect(MockMvcResultMatchers.jsonPath("$.data[?(@.field == null)].message")
                        .value(contains("시작일은 종료일보다 늦을 수 없습니다.")))
                .andExpect(MockMvcResultMatchers.jsonPath("$.timestamp").exists())
                .andExpect(MockMvcResultMatchers.jsonPath("$.timestamp").isString())
                .andExpect(MockMvcResultMatchers.jsonPath("$.timestamp").value(fixedTime.toString()));
    }

    // 시작일이 종료일보다 늦은 매개변수를 전달하여 교차 매개변수 검증 실패를 유도한다.
    // HandlerMethodValidationException 발생 시 400 상태코드와 상세 오류 응답을 검증한다.
    // 특정 매개변수에 귀속되지 않는 오류의 field가 null로 반환되는지 확인한다.
    @Disabled("Spring Framework 7.1.0에서 교차 매개변수 오류만 발생하는 경우 검증 예외가 발생하지 않는 문제로 비활성화")
    @Test
    @DisplayName("교차 매개변수 유효성 검증 실패 시 상세 오류 응답 반환")
    void invalidCrossParameters() throws Exception {

        // given
        String url = "/test/cross-parameter-validation";

        // when
        MockHttpServletRequestBuilder request = MockMvcRequestBuilders.get(url)
                .param("startDate", "2026-12-10")
                .param("endDate", "2026-12-01");
        ResultActions result = mockMvc.perform(request);

        // then
        result.andExpect(MockMvcResultMatchers.status().isBadRequest())
                .andExpect(MockMvcResultMatchers.jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(MockMvcResultMatchers.jsonPath("$.message").value("잘못된 요청입니다."))
                .andExpect(MockMvcResultMatchers.jsonPath("$.data").isArray())
                .andExpect(MockMvcResultMatchers.jsonPath("$.data").value(hasSize(1)))
                .andExpect(MockMvcResultMatchers.jsonPath("$.data[0].field").hasJsonPath())
                .andExpect(MockMvcResultMatchers.jsonPath("$.data[0].field").value(nullValue()))
                .andExpect(MockMvcResultMatchers.jsonPath("$.data[0].message").value("시작일은 종료일보다 늦을 수 없습니다."))
                .andExpect(MockMvcResultMatchers.jsonPath("$.timestamp").exists())
                .andExpect(MockMvcResultMatchers.jsonPath("$.timestamp").isString())
                .andExpect(MockMvcResultMatchers.jsonPath("$.timestamp").value(fixedTime.toString()));
    }

    // 교차 매개변수 오류가 포함된 HandlerMethodValidationException을 구성한다.
    // 예외 처리기를 직접 호출하여 400 상태코드와 상세 오류 응답을 검증한다.
    @Test
    @DisplayName("교차 매개변수 유효성 검증 예외 처리 단위 테스트")
    void handleCrossParameterValidator() {

        // given
        HandlerMethodValidationException exception = Mockito.mock(HandlerMethodValidationException.class);
        MessageSourceResolvable error = new DefaultMessageSourceResolvable(
                null,
                null,
                "시작일은 종료일보다 늦을 수 없습니다.");
        Mockito.when(exception.isForReturnValue()).thenReturn(false);
        Mockito.when(exception.getCrossParameterValidationResults()).thenReturn(List.of(error));
        Mockito.when(exception.getParameterValidationResults()).thenReturn(List.of());

        GlobalExceptionHandler handler = new GlobalExceptionHandler(apiResponseFactory);

        // when
        ResponseEntity<ApiResponse<?>> response = handler.handleHandlerMethodValidationException(exception);

        // then
        HttpStatusCode statusCode = response.getStatusCode();
        ApiResponse<?> body = response.getBody();

        assertEquals(HttpStatus.BAD_REQUEST, statusCode);
        assertNotNull(body);
        assertEquals("INVALID_REQUEST", body.getCode());
        assertEquals("잘못된 요청입니다.", body.getMessage());

        // 고정 Clock을 기반으로 생성된 응답 시각과 일치하는지 검증
        assertEquals(fixedTime, body.getTimestamp());

        List<?> errors = assertInstanceOf(List.class, body.getData());
        assertEquals(1, errors.size());
        ValidationErrorResponse validationError = assertInstanceOf(ValidationErrorResponse.class, errors.get(0));
        assertNull(validationError.getField());
        assertEquals("시작일은 종료일보다 늦을 수 없습니다.", validationError.getMessage());
    }

    // 제약 조건을 위반하는 반환값을 통해 메서드 반환값 유효성 검증 실패를 유도한다.
    // HandlerMethodValidationException 발생 시 500 상태코드와 서버 오류 응답을 검증한다.
    // 내부 유효성 검증 오류의 상세 정보가 클라이언트에게 노출되지 않는지 확인한다.
    @Test
    @DisplayName("메서드 반환값 유효성 검증 실패 시 서버 오류 응답 반환")
    void invalidReturnValue() throws Exception {

        // given
        String url = "/test/return-value-validation";

        // when
        MockHttpServletRequestBuilder request = MockMvcRequestBuilders.get(url);
        ResultActions result = mockMvc.perform(request);

        // then
        result.andExpect(MockMvcResultMatchers.status().isInternalServerError())
                .andExpect(MockMvcResultMatchers.jsonPath("$.code").value("INTERNAL_SERVER_ERROR"))
                .andExpect(MockMvcResultMatchers.jsonPath("$.message").value("서버 내부 오류가 발생했습니다."))
                .andExpect(MockMvcResultMatchers.jsonPath("$.data").hasJsonPath())
                .andExpect(MockMvcResultMatchers.jsonPath("$.data").value(nullValue()))
                .andExpect(MockMvcResultMatchers.jsonPath("$.timestamp").exists())
                .andExpect(MockMvcResultMatchers.jsonPath("$.timestamp").isString())
                .andExpect(MockMvcResultMatchers.jsonPath("$.timestamp").value(fixedTime.toString()));

        HandlerMethodValidationException exception = assertInstanceOf(
                HandlerMethodValidationException.class,
                result.andReturn().getResolvedException());

        assertTrue(exception.isForReturnValue());
    }

    // 기본 오류 메시지가 null인 유효성 검증 오류 객체를 구성한다.
    // 예외 처리기에서 공통 오류 코드의 메시지를 대체 메시지로 반환하는지 검증한다.
    @Test
    @DisplayName("유효성 검증 기본 메시지가 null인 경우 대체 메시지 반환")
    void nullDefaultValidationMessage() {

        // given
        HandlerMethodValidationException exception = Mockito.mock(HandlerMethodValidationException.class);
        MessageSourceResolvable error = new DefaultMessageSourceResolvable(
                new String[] { "validation.invalid" },
                null,
                null);
        Mockito.when(exception.isForReturnValue()).thenReturn(false);
        Mockito.when(exception.getParameterValidationResults()).thenReturn(List.of());
        Mockito.when(exception.getCrossParameterValidationResults()).thenReturn(List.of(error));

        GlobalExceptionHandler handler = new GlobalExceptionHandler(apiResponseFactory);

        // when
        ResponseEntity<ApiResponse<?>> response = handler.handleHandlerMethodValidationException(exception);

        // then
        HttpStatusCode statusCode = response.getStatusCode();
        ApiResponse<?> body = response.getBody();

        assertEquals(HttpStatus.BAD_REQUEST, statusCode);
        assertNotNull(body);
        assertEquals("INVALID_REQUEST", body.getCode());
        assertEquals("잘못된 요청입니다.", body.getMessage());
        
        // 고정 Clock을 기반으로 생성된 응답 시각과 일치하는지 검증
        assertEquals(fixedTime, body.getTimestamp());

        List<?> errors = assertInstanceOf(List.class, body.getData());
        assertEquals(1, errors.size());
        ValidationErrorResponse validationError = assertInstanceOf(ValidationErrorResponse.class, errors.get(0));
        assertNull(validationError.getField());
        assertEquals("잘못된 요청입니다.", validationError.getMessage());
    }

    // 별도의 전용 예외 처리기가 없는 4xx ErrorResponse 예외를 발생시킨다.
    // 기존 HTTP 상태 코드가 유지되며 공통 클라이언트 오류 응답이 반환되는지 검증한다.
    // 예외의 상세 메시지가 클라이언트에게 노출되지 않는지 확인한다.
    @Test
    @DisplayName("미처리 4xx ErrorResponse 예외 발생 시 공통 오류 응답 반환")
    void unhandledClientErrorResponse() throws Exception {

        // given
        String url = "/test/error-response-client";

        // when
        MockHttpServletRequestBuilder request = MockMvcRequestBuilders.get(url);
        ResultActions result = mockMvc.perform(request);

        // then
        result.andExpect(MockMvcResultMatchers.status().isForbidden())
                .andExpect(MockMvcResultMatchers.jsonPath("$.code").value("CLIENT_ERROR"))
                .andExpect(MockMvcResultMatchers.jsonPath("$.message").value("클라이언트 요청 오류가 발생했습니다."))
                .andExpect(MockMvcResultMatchers.jsonPath("$.data").hasJsonPath())
                .andExpect(MockMvcResultMatchers.jsonPath("$.data").value(nullValue()))
                .andExpect(MockMvcResultMatchers.jsonPath("$.timestamp").exists())
                .andExpect(MockMvcResultMatchers.jsonPath("$.timestamp").isString())
                .andExpect(MockMvcResultMatchers.jsonPath("$.timestamp").value(fixedTime.toString()));

    }

    // 별도의 전용 예외 처리기가 없는 5xx ErrorResponse 예외를 발생시킨다.
    // 기존 HTTP 상태 코드가 유지되며 공통 서버 오류 응답이 반환되는지 검증한다.
    // 서버 내부 예외의 상세 메시지가 클라이언트에게 노출되지 않는지 확인한다.
    @Test
    @DisplayName("미처리 5xx ErrorResponse 예외 발생 시 공통 오류 응답 반환")
    void unhandledServerErrorResponse() throws Exception {

        // given
        String url = "/test/error-response-server";

        // when
        MockHttpServletRequestBuilder request = MockMvcRequestBuilders.get(url);
        ResultActions result = mockMvc.perform(request);

        // then
        result.andExpect(MockMvcResultMatchers.status().isServiceUnavailable())
                .andExpect(MockMvcResultMatchers.jsonPath("$.code").value("INTERNAL_SERVER_ERROR"))
                .andExpect(MockMvcResultMatchers.jsonPath("$.message").value("서버 내부 오류가 발생했습니다."))
                .andExpect(MockMvcResultMatchers.jsonPath("$.data").hasJsonPath())
                .andExpect(MockMvcResultMatchers.jsonPath("$.data").value(nullValue()))
                .andExpect(MockMvcResultMatchers.jsonPath("$.timestamp").exists())
                .andExpect(MockMvcResultMatchers.jsonPath("$.timestamp").isString())
                .andExpect(MockMvcResultMatchers.jsonPath("$.timestamp").value(fixedTime.toString()));
    }

    // HTTP 응답 헤더가 포함된 미처리 ErrorResponse 예외를 발생시킨다.
    // 기존 HTTP 상태 코드와 응답 헤더가 유지되는지 검증한다.
    // 공통 서버 오류 응답이 올바르게 반환되는지 확인한다.
    @Test
    @DisplayName("미처리 ErrorResponse 예외의 기존 응답 헤더 유지")
    void unhandledErrorResponseHeaders() throws Exception {

        // given
        String url = "/test/error-response-headers";

        // when
        MockHttpServletRequestBuilder request = MockMvcRequestBuilders.get(url);
        ResultActions result = mockMvc.perform(request);

        // then
        result.andExpect(MockMvcResultMatchers.status().isServiceUnavailable())
                .andExpect(MockMvcResultMatchers.header().string(HttpHeaders.RETRY_AFTER, "60"))
                .andExpect(MockMvcResultMatchers.jsonPath("$.code").value("INTERNAL_SERVER_ERROR"))
                .andExpect(MockMvcResultMatchers.jsonPath("$.message").value("서버 내부 오류가 발생했습니다."))
                .andExpect(MockMvcResultMatchers.jsonPath("$.data").hasJsonPath())
                .andExpect(MockMvcResultMatchers.jsonPath("$.data").value(nullValue()))
                .andExpect(MockMvcResultMatchers.jsonPath("$.timestamp").exists())
                .andExpect(MockMvcResultMatchers.jsonPath("$.timestamp").isString())
                .andExpect(MockMvcResultMatchers.jsonPath("$.timestamp").value(fixedTime.toString()));
    }

    // 서버가 제공하지 않는 응답 미디어 타입을 Accept 헤더로 요청한다.
    // 콘텐츠 협상 실패 시 406 상태코드가 반환되는지 검증한다.
    // HttpMediaTypeNotAcceptableException이 발생하는지 확인한다.
    @Test
    @DisplayName("지원하지 않는 응답 미디어 타입 요청 시 406 응답 반환")
    void notAcceptable() throws Exception {

        // given
        String url = "/test/not-acceptable";

        // when
        MockHttpServletRequestBuilder request = MockMvcRequestBuilders.get(url).accept(MediaType.APPLICATION_XML);
        ResultActions result = mockMvc.perform(request);

        // then
        result.andExpect(MockMvcResultMatchers.status().isNotAcceptable());
        assertInstanceOf(
                HttpMediaTypeNotAcceptableException.class,
                result.andReturn().getResolvedException());
    }

}