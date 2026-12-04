package com.calogie.backend.global.exception;

import java.util.ArrayList;
import java.util.List;

import org.springframework.context.MessageSourceResolvable;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.ErrorResponse;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import com.calogie.backend.global.response.ApiResponse;
import com.calogie.backend.global.response.ValidationErrorResponse;

import lombok.extern.slf4j.Slf4j;

@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

        @ExceptionHandler(BusinessException.class)
        public ResponseEntity<ApiResponse<Void>> handleBusinessException(BusinessException e) {
                ErrorCode errorCode = e.getErrorCode();

                log.warn("비즈니스 예외 발생 - type: {}, code: {}, message: {}",
                                e.getClass().getSimpleName(),
                                errorCode.getCode(),
                                errorCode.getMessage());

                return ResponseEntity.status(errorCode.getStatus()).body(ApiResponse.error(errorCode));
        }

        // MethodArgumentNotValidException
        // 컨트롤러의 메서드 인자에 대한 데이터 바인딩 및 유효성 검증 과정에서
        // 검증 오류가 발생했을 때 처리하는 예외
        // 필드 수준 및 객체 수준의 검증 실패 정보를 목록으로 반환
        @ExceptionHandler(MethodArgumentNotValidException.class)
        public ResponseEntity<ApiResponse<List<ValidationErrorResponse>>> handleMethodArgumentNotValidException(
                        MethodArgumentNotValidException e) {
                CommonErrorCode errorCode = CommonErrorCode.INVALID_REQUEST;

                List<ObjectError> errors = e.getBindingResult().getAllErrors();

                List<ValidationErrorResponse> validationErrorResponses = errors.stream()
                                .map(error -> ValidationErrorResponse.of(
                                                error instanceof FieldError fieldError
                                                                ? fieldError.getField()
                                                                : null,
                                                error.getDefaultMessage() == null
                                                                ? errorCode.getMessage()
                                                                : error.getDefaultMessage()))
                                .toList();

                log.debug("유효성 검증 실패 - type: {}, code: {}, errorCount: {}",
                                e.getClass().getSimpleName(),
                                errorCode.getCode(),
                                validationErrorResponses.size());

                return ResponseEntity.status(errorCode.getStatus())
                                .body(ApiResponse.error(errorCode, validationErrorResponses));
        }

        // HttpMessageNotReadableException -> 잘못된 JSON 문법이나 자료형 불일치 등으로 요청 본문을 읽거나 변환하는데
        // 실패했을 때 발생하는 예외
        @ExceptionHandler(HttpMessageNotReadableException.class)
        public ResponseEntity<ApiResponse<Void>> handleHttpMessageNotReadableException(
                        HttpMessageNotReadableException e) {
                CommonErrorCode errorCode = CommonErrorCode.INVALID_REQUEST;

                log.warn("요청 본문 변환 실패 - type: {}, code: {}",
                                e.getClass().getSimpleName(),
                                errorCode.getCode());

                return ResponseEntity.status(errorCode.getStatus()).body(ApiResponse.error(errorCode));
        }

        // HttpRequestMethodNotSupportedException -> 서버에서 지원하지 않는 HTTP Method로 요청했을 때
        // 발생하는 예외
        @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
        public ResponseEntity<ApiResponse<Void>> handleHttpRequestMethodNotSupportedException(
                        HttpRequestMethodNotSupportedException e) {
                CommonErrorCode errorCode = CommonErrorCode.METHOD_NOT_ALLOWED;

                log.warn("지원하지 않는 HTTP 메서드 요청 - type: {}, code: {}, method: {}",
                                e.getClass().getSimpleName(),
                                errorCode.getCode(),
                                e.getMethod());

                return ResponseEntity.status(errorCode.getStatus()).headers(e.getHeaders())
                                .body(ApiResponse.error(errorCode));
        }

        // HttpMediaTypeNotSupportedException -> 서버에서 지원하지 않는 Content-Type으로 요청했을 때 발생하는
        // 예외
        @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
        public ResponseEntity<ApiResponse<Void>> handleHttpMediaTypeNotSupportedException(
                        HttpMediaTypeNotSupportedException e) {
                CommonErrorCode errorCode = CommonErrorCode.UNSUPPORTED_MEDIA_TYPE;

                log.warn("지원하지 않는 미디어 타입 요청 - type: {}, code: {}, contentType: {}",
                                e.getClass().getSimpleName(),
                                errorCode.getCode(),
                                e.getContentType());

                return ResponseEntity.status(errorCode.getStatus()).headers(e.getHeaders())
                                .body(ApiResponse.error(errorCode));
        }

        // MissingServletRequestParameterException -> 필수 요청 파라미터가 누락되었을 때 발생하는 예외
        @ExceptionHandler(MissingServletRequestParameterException.class)
        public ResponseEntity<ApiResponse<Void>> handleMissingServletRequestParameterException(
                        MissingServletRequestParameterException e) {
                CommonErrorCode errorCode = CommonErrorCode.INVALID_REQUEST;

                log.warn("필수 요청 파라미터 누락 - type: {}, code: {}, parameterName: {}, parameterType: {}",
                                e.getClass().getSimpleName(),
                                errorCode.getCode(),
                                e.getParameterName(),
                                e.getParameterType());

                return ResponseEntity.status(errorCode.getStatus()).body(ApiResponse.error(errorCode));
        }

        // MethodArgumentTypeMismatchException -> 요청 파라미터 또는 Path Variable의 자료형이 일치하지 않는
        // 경우 발생하는 예외
        @ExceptionHandler(MethodArgumentTypeMismatchException.class)
        public ResponseEntity<ApiResponse<Void>> handleMethodArgumentTypeMismatchException(
                        MethodArgumentTypeMismatchException e) {
                CommonErrorCode errorCode = CommonErrorCode.INVALID_REQUEST;

                log.warn("요청 파라미터 자료형 불일치 - type: {}, code: {}, parameterName: {}, requiredType: {}",
                                e.getClass().getSimpleName(),
                                errorCode.getCode(),
                                e.getName(),
                                e.getRequiredType());

                return ResponseEntity.status(errorCode.getStatus()).body(ApiResponse.error(errorCode));
        }

        // NoResourceFoundException -> 존재하지 않는 경로로 요청했을 때 발생할 수 있는 예외
        @ExceptionHandler(NoResourceFoundException.class)
        public ResponseEntity<ApiResponse<Void>> handleNoResourceFoundException(NoResourceFoundException e) {
                CommonErrorCode errorCode = CommonErrorCode.RESOURCE_NOT_FOUND;

                log.warn("요청 리소스 조회 실패 - type: {}, code: {}, method: {}",
                                e.getClass().getSimpleName(),
                                errorCode.getCode(),
                                e.getHttpMethod());

                return ResponseEntity.status(errorCode.getStatus()).body(ApiResponse.error(errorCode));
        }

        // HandlerMethodValidationException
        // 컨트롤러 메서드 수준의 유효성 검증에 실패했을 때 발생하는 예외
        // 개별 매개변수, 매개변수 내부 객체, 교차 매개변수 및 반환값의
        // 유효성 검증 실패를 처리
        // 요청 매개변수 검증 실패 -> 400 INVALID_REQUEST, 상세 검증 오류 목록 반환
        // 반환값 검증 실패 -> 500 INTERNAL_SERVER_ERROR, 상세 검증 오류 미노출
        @ExceptionHandler(HandlerMethodValidationException.class)
        public ResponseEntity<ApiResponse<?>> handleHandlerMethodValidationException(
                        HandlerMethodValidationException e) {

                CommonErrorCode errorCode = e.isForReturnValue()
                                ? CommonErrorCode.INTERNAL_SERVER_ERROR
                                : CommonErrorCode.INVALID_REQUEST;

                if (e.isForReturnValue()) {
                        log.error("컨트롤러 반환값 유효성 검증 실패", e);
                } else {
                        List<ParameterValidationResult> validationResults = e.getParameterValidationResults();

                        List<ValidationErrorResponse> validationErrorResponses = new ArrayList<>();

                        for (ParameterValidationResult result : validationResults) {
                                String parameterName = result.getMethodParameter().getParameterName();

                                List<MessageSourceResolvable> parameterErrors = result.getResolvableErrors();

                                for (MessageSourceResolvable error : parameterErrors) {
                                        String message = error.getDefaultMessage() == null
                                                        ? errorCode.getMessage()
                                                        : error.getDefaultMessage();

                                        String fieldName;

                                        if (error instanceof FieldError fieldError) {
                                                fieldName = fieldError.getField();
                                        } else if (error instanceof ObjectError) {
                                                fieldName = null;
                                        } else {
                                                fieldName = parameterName;
                                        }

                                        validationErrorResponses.add(ValidationErrorResponse.of(fieldName, message));
                                }
                        }

                        List<MessageSourceResolvable> crossParameterErrors = e.getCrossParameterValidationResults();

                        for (MessageSourceResolvable error : crossParameterErrors) {
                                String message = error.getDefaultMessage() == null
                                                ? errorCode.getMessage()
                                                : error.getDefaultMessage();

                                validationErrorResponses.add(ValidationErrorResponse.of(null, message));
                        }

                        log.warn("컨트롤러 매개변수 유효성 검증 실패 - type: {}, code: {}, errorCount: {}",
                                        e.getClass().getSimpleName(),
                                        errorCode.getCode(),
                                        validationErrorResponses.size());

                        return ResponseEntity.status(errorCode.getStatus())
                                        .body(ApiResponse.error(errorCode, validationErrorResponses));
                }

                return ResponseEntity.status(errorCode.getStatus()).body(ApiResponse.error(errorCode));
        }

        @ExceptionHandler(Exception.class)
        public ResponseEntity<ApiResponse<Void>> handleException(Exception e) {

                if (e instanceof ErrorResponse errorResponse) {

                        HttpStatusCode statusCode = errorResponse.getStatusCode();

                        ErrorCode errorCode = statusCode.is4xxClientError()
                                        ? SpringErrorCode.of(statusCode, "CLIENT_ERROR", "클라이언트 요청 오류가 발생했습니다.")
                                        : SpringErrorCode.of(statusCode,
                                                        CommonErrorCode.INTERNAL_SERVER_ERROR.getCode(),
                                                        CommonErrorCode.INTERNAL_SERVER_ERROR.getMessage());

                        if (statusCode.is4xxClientError()) {
                                log.warn("클라이언트 요청 오류 - type: {}, status: {}",
                                                e.getClass().getSimpleName(),
                                                statusCode.value());
                        } else {
                                log.error("Spring MVC 서버 오류 발생", e);
                        }

                        return ResponseEntity.status(errorCode.getStatus()).headers(errorResponse.getHeaders())
                                        .body(ApiResponse.error(errorCode));
                }

                CommonErrorCode errorCode = CommonErrorCode.INTERNAL_SERVER_ERROR;

                log.error("서버 내부 오류가 발생했습니다.", e);

                return ResponseEntity.status(errorCode.getStatus()).body(ApiResponse.error(errorCode));
        }

}
