package com.calogie.backend.domain.auth.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.calogie.backend.domain.auth.code.AuthSuccessCode;
import com.calogie.backend.domain.auth.dto.request.SignupRequestDto;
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

    // 공통 오류 응답 객체 생성을 담당하는 Factory
    private final ApiResponseFactory apiResponseFactory;

    @PostMapping("/signup")
    public ResponseEntity<ApiResponse<SignupResponseDto>> signup(@RequestBody @Valid SignupRequestDto requestDto) {

        return ResponseEntity
                .status(AuthSuccessCode.SIGNUP_SUCCESS.getStatus())
                .body(apiResponseFactory.success(AuthSuccessCode.SIGNUP_SUCCESS, authService.signup(requestDto)));
    }

}
