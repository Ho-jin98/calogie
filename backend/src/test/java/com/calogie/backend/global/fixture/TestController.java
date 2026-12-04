package com.calogie.backend.global.fixture;

import java.time.LocalDate;
import java.util.Map;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import com.calogie.backend.domain.user.code.UserErrorCode;
import com.calogie.backend.domain.user.exception.UserException;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

// GlobalExceptionHandler의 동작을 검증하기 위한 테스트 전용 컨트롤러.
// 실제 비즈니스 로직이나 DB 접근 없이 예외를 직접 발생시키거나,
// Spring MVC의 요청 처리 과정에서 예외가 발생하도록 테스트 환경을 제공한다.

@RestController
@RequestMapping("/test")
public class TestController {

    // UserException을 직접 발생시켜 비즈니스 예외 처리를 검증하기 위한 API.
    // 지원하지 않는 HTTP Method 요청에 대한 테스트에서도 재사용한다.
    @GetMapping("/business-exception")
    public void businessException() {

        throw new UserException(UserErrorCode.USER_NOT_FOUND);

    }

    // RuntimeException을 직접 발생시키기 위한 API.
    // 별도로 처리하지 않은 일반 예외에 대한 공통 500 오류 응답을 검증할 때 사용한다.
    @GetMapping("/general-exception")
    public void generalException() {

        throw new RuntimeException("테스트용 서버 내부 오류");
    }

    // @RequestBody를 통한 JSON 역직렬화 과정을 검증하기 위한 API.
    // JSON 문법 오류, 필드 타입 불일치, 지원하지 않는 Content-Type 테스트에 사용한다.
    // 요청 처리 과정 자체를 검증하므로 메서드 본문에는 별도의 로직을 작성하지 않는다.
    @PostMapping("/request-body")
    public void requestBody(@RequestBody TestRequestDto request) {

    }

    // Query Parameter를 전달받는 테스트용 API.
    // 필수 파라미터 누락 및 파라미터 타입 변환 실패에 대한 예외 처리 검증에 사용한다.
    @GetMapping("/request-param")
    public void requestParam(@RequestParam Long id) {

    }

    // 존재하지 않는 리소스에 대한 예외 상황을 재현하기 위한 API.
    // NoResourceFoundException을 직접 발생시켜 공통 404 오류 응답을 검증할 때 사용한다.
    @GetMapping("/resource-not-found")
    public void resourceNotFound() throws NoResourceFoundException {

        throw new NoResourceFoundException(
                HttpMethod.GET,
                "/test/resource-not-found",
                "test/resource-not-found");
    }

    // 요청 Body를 DTO로 역직렬화한 후 @Valid를 통해 유효성 검증을 수행하는 API.
    // DTO 필드의 유효성 검증 실패 및 상세 오류 응답을 검증하는 데 사용한다.
    @PostMapping("/validation")
    public void validation(@RequestBody @Valid TestValidationRequestDto request) {

    }

    // 요청 Body를 DTO로 역직렬화한 후 객체 수준의 유효성 검증을 수행하는 API.
    // 시작일과 종료일의 관계가 유효하지 않을 때 발생하는 상세 오류 응답을 검증하는 데 사용한다.
    @PostMapping("/object-validation")
    public void objectValidation(@RequestBody @Valid TestObjectValidationRequestDto request) {

    }

    // 메서드 매개변수에 직접 제약 조건을 적용하여 유효성 검증을 수행하는 API.
    // HandlerMethodValidationException 발생 시 상세 오류 응답을 검증하는 데 사용한다.
    @GetMapping("/method-validation")
    public void methodValidation(@RequestParam @Min(value = 0, message = "페이지 번호는 0 이상이어야 합니다.") Integer page) {

    }

    // 메서드 수준 유효성 검증에서 DTO의 필드 및 객체 수준 검증을 함께 수행하는 API.
    // HandlerMethodValidationException에 포함된 FieldError와 ObjectError 처리를 검증하는 데
    // 사용한다.
    @PostMapping("/method-validation-dto")
    public void methodValidationDto(
            @RequestBody @Valid TestObjectValidationRequestDto request,
            @RequestParam @Min(1) Integer size) {

    }

    // 메서드의 시작일과 종료일 매개변수 간의 관계를 검증하는 테스트용 API.
    // 교차 매개변수 유효성 검증 실패에 대한 상세 오류 응답을 검증하는 데 사용한다.
    @GetMapping("/cross-parameter-validation")
    @ValidDateParameters
    public void crossParameterValidation(
            @RequestParam @NotNull @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @NotNull @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {

    }

    // 메서드 반환값에 직접 제약 조건을 적용하고 null을 반환하여 유효성 검증 실패를 유도한다.
    // HandlerMethodValidationException 발생 시 서버 오류 응답 처리를 검증하는 데 사용한다.
    @GetMapping("/return-value-validation")
    @NotNull
    public String returnValueValidation() {

        return null;
    }

    // 별도의 전용 예외 처리기가 없는 4xx ErrorResponse 예외를 발생시킨다.
    // 기존 HTTP 상태 코드 유지 및 공통 클라이언트 오류 응답을 검증하는 데 사용한다.
    @GetMapping("/error-response-client")
    public void errorResponseClient() {

        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "접근 권한이 없습니다.");
    }

    // 별도의 전용 예외 처리기가 없는 5xx ErrorResponse 예외를 발생시킨다.
    // 기존 HTTP 상태 코드 유지 및 공통 서버 오류 응답을 검증하는 데 사용한다.
    @GetMapping("/error-response-server")
    public void errorResponseServer() {

        throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "외부 서비스 연결에 실패했습니다.");
    }

    // HTTP 응답 헤더가 포함된 ErrorResponse 예외를 발생시킨다.
    // 예외 처리 과정에서 기존 응답 헤더가 유지되는지 검증하는 데 사용한다.
    @GetMapping("/error-response-headers")
    public void errorResponseHeaders() {

        throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "서비스를 일시적으로 사용할 수 없습니다.") {

            @Override
            public HttpHeaders getHeaders() {
                HttpHeaders headers = new HttpHeaders();
                headers.set(HttpHeaders.RETRY_AFTER, "60");
                return headers;
            }

        };
    }

    // JSON 형식의 응답만 제공하도록 제한한 테스트용 API.
    // 지원하지 않는 응답 형식을 요청했을 때 콘텐츠 협상 실패를 검증하는 데 사용한다.
    @GetMapping(value = "/not-acceptable", produces = MediaType.APPLICATION_JSON_VALUE)
    public Map<String, String> notAcceptable() {

        return Map.of("message", "success");
    }

}
