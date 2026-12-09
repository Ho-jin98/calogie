package com.calogie.backend.security.response;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;

import com.calogie.backend.global.exception.CommonErrorCode;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

// 인증 및 인가 실패 시 공통 JSON 오류 응답 생성 동작을 검증하는 단위 테스트 클래스
// HTTP 상태 코드, Content-Type, 문자 인코딩 및 JSON 응답 구조를 검증
public class SecurityResponseWriterTest {

    private JsonMapper jsonMapper;
    private SecurityResponseWriter securityResponseWriter;

    @BeforeEach
    void setUp() {

        jsonMapper = JsonMapper.builder().build();
        securityResponseWriter = new SecurityResponseWriter(jsonMapper);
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
        assertTrue(jsonNode.get("timestamp").isString());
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
        assertTrue(jsonNode.get("timestamp").isString());
    }

}
