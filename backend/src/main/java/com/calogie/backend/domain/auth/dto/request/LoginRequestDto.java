package com.calogie.backend.domain.auth.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

// 로그인 요청에 필요한 이메일과 비밀번호를 전달받는 DTO
// 인증 처리에 필요한 필수 입력값, 길이 및 허용 문자 범위를 검증
public record LoginRequestDto(

        @NotBlank(message = "이메일을 입력해 주세요.")
        @Email(message = "이메일 형식이 올바르지 않습니다.")
        @Size(max = 255, message = "이메일은 255자 이하로 입력해 주세요.")
        String email,

        @NotBlank(message = "비밀번호를 입력해 주세요.")
        @Size(max = 64, message = "비밀번호는 64자 이하로 입력해 주세요.")
        @Pattern(
            regexp = "^[A-Za-z0-9!@#*()?.]+$",
            message = "비밀번호는 영문, 숫자 및 허용된 특수문자만 사용할 수 있습니다. (허용 특수문자: ! @ # * ( ) ? .)")
        String password
) {
}
