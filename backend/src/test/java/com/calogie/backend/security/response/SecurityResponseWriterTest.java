package com.calogie.backend.security.response;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;

import com.calogie.backend.global.exception.CommonErrorCode;
import com.calogie.backend.global.response.ApiResponseFactory;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

// 인증 및 인가 실패 시 공통 JSON 오류 응답 생성 동작을 검증하는 단위 테스트 클래스
// HTTP 상태 코드, Content-Type, 문자 인코딩 및 JSON 응답 구조를 검증
public class SecurityResponseWriterTest {

    private JsonMapper jsonMapper;
    private SecurityResponseWriter securityResponseWriter;

    // 응답 생성 시각 및 JSON 직렬화 결과를 검증하기 위한 고정 시각
    private final Instant fixedTime = Instant.parse("2026-12-15T08:00:00.123456789Z");

    // 실제 시스템 시각에 의존하지 않도록 UTC 기반 고정 Clock 생성
    private final Clock fixedClock = Clock.fixed(fixedTime, ZoneOffset.UTC);

    @BeforeEach
    void setUp() {

        jsonMapper = JsonMapper.builder().build();

        // 고정 Clock을 전달하여 실제 응답 생성 Factory 구성
        ApiResponseFactory apiResponseFactory = new ApiResponseFactory(fixedClock);

        // JSON 직렬화와 응답 객체 생성에 필요한 의존성을 생성자로 전달
        securityResponseWriter = new SecurityResponseWriter(jsonMapper, apiResponseFactory);
    }

    // 인증 실패 시 공통 JSON 오류 응답이 정상적으로 작성되는지 검증
    // HTTP 401 상태 코드, 응답 헤더 및 JSON Body를 확인
    @Test
    @DisplayName("인증 실패 오류에 대한 HTTP 401 JSON 응답을 작성한다.")
    void writeUnauthorizedResponse() throws Exception {

        // given
        MockHttpServletResponse response = new MockHttpServletResponse();

        // when
        securityResponseWriter.writeErrorResponse(response, CommonErrorCode.UNAUTHORIZED);

        // then
        String responseBody = response.getContentAsString();
        JsonNode jsonNode = jsonMapper.readTree(responseBody);

        assertEquals(401, response.getStatus());
        assertTrue(MediaType.APPLICATION_JSON.isCompatibleWith(MediaType.parseMediaType(response.getContentType())));
        assertEquals(StandardCharsets.UTF_8.name(), response.getCharacterEncoding());

        assertEquals("UNAUTHORIZED", jsonNode.get("code").stringValue());
        assertEquals("인증이 필요한 요청입니다.", jsonNode.get("message").stringValue());
        assertTrue(jsonNode.get("data").isNull());

        // timestamp가 JSON 문자열로 직렬화되었는지 검증
        assertTrue(jsonNode.get("timestamp").isString());

        // UTC 기준 ISO-8601 형식과 초 미만의 정밀도가 유지되는지 검증
        assertEquals(fixedTime.toString(), jsonNode.get("timestamp").stringValue());
    }

    // 인가 실패 시 공통 JSON 오류 응답이 정상적으로 작성되는지 검증
    // HTTP 403 상태 코드, 응답 헤더 및 JSON Body를 확인
    @Test
    @DisplayName("인가 실패 오류에 대한 HTTP 403 JSON 응답을 작성한다.")
    void writeForbiddenResponse() throws Exception {

        // given
        MockHttpServletResponse response = new MockHttpServletResponse();

        // when
        securityResponseWriter.writeErrorResponse(response, CommonErrorCode.FORBIDDEN);

        // then
        String responseBody = response.getContentAsString();
        JsonNode jsonNode = jsonMapper.readTree(responseBody);

        assertEquals(403, response.getStatus());
        assertTrue(MediaType.APPLICATION_JSON.isCompatibleWith(MediaType.parseMediaType(response.getContentType())));
        assertEquals(StandardCharsets.UTF_8.name(), response.getCharacterEncoding());

        assertEquals("FORBIDDEN", jsonNode.get("code").stringValue());
        assertEquals("접근 권한이 없습니다.", jsonNode.get("message").stringValue());
        assertTrue(jsonNode.get("data").isNull());

        // timestamp가 JSON 문자열로 직렬화되었는지 검증
        assertTrue(jsonNode.get("timestamp").isString());

        // UTC 기준 ISO-8601 형식과 초 미만의 정밀도가 유지되는지 검증
        assertEquals(fixedTime.toString(), jsonNode.get("timestamp").stringValue());
    }

}
