package com.calogie.backend.domain.auth.controller;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.calogie.backend.domain.auth.code.AuthSuccessCode;
import com.calogie.backend.domain.auth.dto.request.SignupRequestDto;
import com.calogie.backend.domain.auth.dto.response.CsrfTokenResponseDto;
import com.calogie.backend.domain.auth.dto.response.SignupResponseDto;
import com.calogie.backend.domain.auth.service.AuthService;
import com.calogie.backend.global.response.ApiResponse;
import com.calogie.backend.global.response.ApiResponseFactory;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;

    // 공통 성공 및 오류 응답 객체 생성을 담당하는 Factory
    private final ApiResponseFactory apiResponseFactory;

    @PostMapping("/signup")
    public ResponseEntity<ApiResponse<SignupResponseDto>> signup(@RequestBody @Valid SignupRequestDto requestDto) {

        return ResponseEntity
                .status(AuthSuccessCode.SIGNUP_SUCCESS.getStatus())
                .body(apiResponseFactory.success(AuthSuccessCode.SIGNUP_SUCCESS, authService.signup(requestDto)));
    }

    // 클라이언트에서 CSRF 검증에 사용할 Header 이름과 마스킹된 Token 반환
    // CSRF Token을 포함한 응답이 캐시에 저장되지 않도록 설정
    @GetMapping("/csrf")
    public ResponseEntity<ApiResponse<CsrfTokenResponseDto>> csrf(CsrfToken csrfToken) {

        // Spring Security가 관리하는 CSRF Token 객체에서 Header 이름과 Token 조회,
        // 지연된 CSRF Token의 조회 또는 생성을 유도하고 응답 DTO 구성
        CsrfTokenResponseDto responseDto = new CsrfTokenResponseDto(
                csrfToken.getHeaderName(),
                csrfToken.getToken());

        // CSRF Token이 포함된 응답의 캐싱을 방지하고 공통 성공 응답 반환
        return ResponseEntity
                .status(AuthSuccessCode.CSRF_TOKEN_ISSUE_SUCCESS.getStatus())

                // CSRF Token을 포함하는 응답이 브라우저나 중간 캐시에 저장되지 않도록 설정
                .cacheControl(CacheControl.noStore())
                .body(apiResponseFactory.success(AuthSuccessCode.CSRF_TOKEN_ISSUE_SUCCESS, responseDto));
    }

}
