package com.calogie.backend.domain.auth.dto.response;

import com.calogie.backend.domain.user.entity.User;

// 로그인 성공 시 클라이언트에게 반환하는 응답 DTO
// 로그인한 사용자의 식별자와 발급된 Access Token을 포함
public record LoginResponseDto(

        Long id,
        String accessToken) {

    // User 엔터티와 발급된 Access Token을 전달받아 응답 DTO 생성
    // 사용자 식별자와 Access Token을 포함한 LoginResponseDto 반환
    public static LoginResponseDto of(User user, String accessToken) {
        return new LoginResponseDto(
                user.getId(),
                accessToken);
    }
}
