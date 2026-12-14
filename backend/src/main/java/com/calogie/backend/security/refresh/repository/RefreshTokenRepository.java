package com.calogie.backend.security.refresh.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.calogie.backend.security.refresh.entity.RefreshToken;

// Refresh Token의 영속성 관리를 담당하는 Repository
// 토큰 해시값을 기준으로 Refresh Token 조회
public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {

    // 토큰 해시값을 기준으로 RefreshToken 조회
    // 조회 결과가 존재하지 않는 경우 Optional.empty() 반환
    Optional<RefreshToken> findByTokenHash(String tokenHash);
}
