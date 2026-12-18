package com.calogie.backend.domain.auth.dto.response;

// CSRF Token 발급 API의 응답 데이터를 전달하는 DTO
// 클라이언트에서 사용할 요청 Header 이름과 마스킹된 CSRF Token을 포함
public record CsrfTokenResponseDto(

        String headerName,
        String token) {
}
