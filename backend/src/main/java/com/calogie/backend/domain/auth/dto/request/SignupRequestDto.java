package com.calogie.backend.domain.auth.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SignupRequestDto(

    @NotBlank(message = "닉네임은 필수입니다.")
    @Size(max = 100, message = "닉네임은 100자 이하여야 합니다.")
    String nickname,

    @NotBlank(message = "이메일은 필수입니다.")
    @Size(max = 255, message = "이메일은 255자 이하여야 합니다.")
    @Email(message = "이메일 형식이 올바르지 않습니다.")
    String email,

    @NotBlank(message = "비밀번호는 필수입니다.")
    @Size(min = 8, max = 64, message = "비밀번호는 8자 이상 64자 이하여야 합니다.")
    @Pattern(
        regexp = "^(?=.*[A-Za-z])(?=.*[0-9])(?=.*[\\p{Punct}])[A-Za-z0-9\\p{Punct}]+$",
        message = "비밀번호는 영문, 숫자, 특수문자를 각각 1자 이상 포함해야 하며, 공백 및 한글은 사용할 수 없습니다.")
    String password
) {
}
