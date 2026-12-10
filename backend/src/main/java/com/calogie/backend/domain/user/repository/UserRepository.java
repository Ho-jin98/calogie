package com.calogie.backend.domain.user.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.calogie.backend.domain.user.entity.User;

// 사용자 엔터티의 저장 및 조회를 담당하는 Repository
// 회원가입 시 중복 여부 확인 및 로그인 시 사용자 조회 기능을 제공
public interface UserRepository extends JpaRepository<User, Long> {

    // 회원가입 시 이메일 중복 여부 판단에 사용
    boolean existsByEmail(String email);

    // 회원가입 시 닉네임 중복 여부 판단에 사용
    boolean existsByNickname(String nickname);

    // 로그인 시 이메일을 기준으로 사용자 조회
    Optional<User> findByEmail(String email);
}
