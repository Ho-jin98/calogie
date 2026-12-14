package com.calogie.backend.security.refresh.entity;

import java.time.LocalDateTime;

import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import com.calogie.backend.domain.user.entity.User;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

// Refresh Token의 해시값과 로그인 세션 정보를 관리하는 엔터티
// 토큰 소유 사용자, 토큰 만료 시각 및 최대 세션 만료 시각을 관리
@Entity
@Table(name = "refresh_tokens",
        uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_refresh_tokens_token_hash",
            columnNames = "token_hash")
        }
    )
@Getter
@EntityListeners(AuditingEntityListener.class)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RefreshToken {

    // Refresh Token의 고유 식별자
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "refresh_token_id")
    private Long id;

    // Refresh Token을 소유한 사용자
    // 한 명의 사용자는 여러 개의 Refresh Token을 가질 수 있음
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    // Refresh Token 원문 대신 SHA-256 해시값 저장
    @Column(name = "token_hash", nullable = false, length = 64)
    private String tokenHash;

    // 현재 Refresh Token의 만료 시각
    @Column(name = "expires_at", nullable = false)
    private LocalDateTime expiresAt;

    // 최초 로그인 시 결정된 최대 세션 만료 시각
    // Refresh Token Rotation 이후에도 동일한 값 유지
    @Column(name = "session_expires_at", nullable = false)
    private LocalDateTime sessionExpiresAt;

    // JPA Auditing을 통해 최초 생성 시각 자동 관리
    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    // RefreshToken 생성에 필요한 필드 초기화
    // 외부에서 직접 생성자를 호출하지 못하도록 private으로 선언
    private RefreshToken(User user, String tokenHash, LocalDateTime expiresAt, LocalDateTime sessionExpiresAt) {
        this.user = user;
        this.tokenHash = tokenHash;
        this.expiresAt = expiresAt;
        this.sessionExpiresAt = sessionExpiresAt;
    }

    // RefreshToken 객체 생성을 위한 정적 팩토리 메서드
    // 사용자 정보, 해시값 및 만료 시각을 전달받아 객체 생성
    public static RefreshToken create(
        User user,
        String tokenHash,
        LocalDateTime expiresAt,
        LocalDateTime sessionExpiresAt
    ) {
        return new RefreshToken(
            user,
            tokenHash,
            expiresAt,
            sessionExpiresAt
        );
    }

}