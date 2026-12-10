package com.calogie.backend.domain.auth.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

// 회원가입 요청에 필요한 닉네임, 이메일 및 비밀번호를 전달받는 DTO
// 각 입력값의 유효성 및 신규 비밀번호 설정 정책 충족 여부를 검증
public record SignupRequestDto(

        @NotBlank(message = "닉네임을 입력해주세요.")
        @Size(max = 100, message = "닉네임은 100자 이하로 입력해 주세요.")
        String nickname,

        @NotBlank(message = "이메일을 입력해 주세요.")
        @Size(max = 255, message = "이메일은 255자 이하로 입력해 주세요.")
        @Email(message = "이메일 형식이 올바르지 않습니다.")
        String email,

        @NotBlank(message = "비밀번호를 입력해 주세요.")
        @Size(min = 8, max = 64, message = "비밀번호는 8 ~ 64자로 입력해 주세요.")
        @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*[0-9])(?=.*[!@#*()?.])[A-Za-z0-9!@#*()?.]+$", message = "비밀번호는 영문, 숫자, 허용된 특수문자만 사용할 수 있으며, 각각 1자 이상 포함해야 합니다. (허용 특수문자: ! @ # * ( ) ? .)")
        String password
    ) {
}
