package com.calogie.backend.domain.auth.dto.response;

import com.calogie.backend.domain.user.entity.User;

public record SignupResponseDto(

    Long id

) {

    public static SignupResponseDto from(User user) {

        return new SignupResponseDto(user.getId());
    }
}
