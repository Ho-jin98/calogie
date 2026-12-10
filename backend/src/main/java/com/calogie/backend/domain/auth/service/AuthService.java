package com.calogie.backend.domain.auth.service;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.calogie.backend.domain.auth.code.AuthErrorCode;
import com.calogie.backend.domain.auth.dto.request.LoginRequestDto;
import com.calogie.backend.domain.auth.dto.request.SignupRequestDto;
import com.calogie.backend.domain.auth.dto.response.SignupResponseDto;
import com.calogie.backend.domain.auth.exception.AuthException;
import com.calogie.backend.domain.user.code.UserErrorCode;
import com.calogie.backend.domain.user.entity.User;
import com.calogie.backend.domain.user.exception.UserException;
import com.calogie.backend.domain.user.repository.UserRepository;
import com.calogie.backend.global.util.ConstraintViolationUtils;

import lombok.RequiredArgsConstructor;

// 회원가입, 로그인 등 인증 도메인의 비즈니스 로직을 담당하는 Service
// 사용자 인증 및 인증 관련 데이터의 조회와 변경 흐름을 관리
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    // 이메일 및 닉네임 중복 검증과 비밀번호 해시 처리를 거쳐 회원가입 수행
    // 사용자 저장 성공 시 SignupResponseDto를 반환하고 중복 발생 시 예외 처리
    @Transactional
    public SignupResponseDto signup(SignupRequestDto requestDto) {

        // 이메일 중복 여부 확인
        boolean emailExists = userRepository.existsByEmail(requestDto.email());

        // 이미 존재하는 이메일이면 예외
        if (emailExists) {
            throw new UserException(UserErrorCode.EMAIL_ALREADY_EXISTS);
        }

        // 닉네임 중복 여부 확인
        boolean nicknameExists = userRepository.existsByNickname(requestDto.nickname());

        // 이미 존재하는 닉네임이면 예외
        if (nicknameExists) {
            throw new UserException(UserErrorCode.NICKNAME_ALREADY_EXISTS);
        }

        // 비밀번호 해시화
        String encodedPassword = passwordEncoder.encode(requestDto.password());

        // 유저 생성
        User createUser = User.create(requestDto.email(), requestDto.nickname(), encodedPassword);

        try {
            // 생성된 유저 저장 및 즉시 Flush 수행
            // 트랜잭션 커밋 이전에 SQL을 DB에 반영하여 UNIQUE 제약조건 위반 예외를 처리할 수 있도록 함
            User savedUser = userRepository.saveAndFlush(createUser);

            // SignupResponseDto 반환
            return SignupResponseDto.from(savedUser);
        } catch (DataIntegrityViolationException e) {

            // 위반한 DB 제약조건 이름 추출 및 정규화
            String constraintName = ConstraintViolationUtils.extractConstraintName(e);

            // 이메일 UNIQUE 제약조건 위반
            if ("UK_USERS_EMAIL".equalsIgnoreCase(constraintName)) {
                throw new UserException(UserErrorCode.EMAIL_ALREADY_EXISTS);
            }

            // 닉네임 UNIQUE 제약조건 위반
            if ("UK_USERS_NICKNAME".equalsIgnoreCase(constraintName)) {
                throw new UserException(UserErrorCode.NICKNAME_ALREADY_EXISTS);
            }

            // 처리 대상이 아닌 데이터 무결성 위반 예외는 그대로 전달
            throw e;
        }

    }

    // 이메일과 비밀번호를 기반으로 사용자 인증 수행
    // 인증 성공 시 User 엔터티를 반환하고 실패 시 AuthException 발생
    public User authenticate(LoginRequestDto requestDto) {

        // 이메일을 기준으로 사용자 엔터티 조회
        User findUser = userRepository.findByEmail(requestDto.email())
                .orElseThrow(() -> new AuthException(AuthErrorCode.INVALID_CREDENTIALS));

        // 입력받은 원문 비밀번호와 DB에 저장된 비밀번호 해시값의 일치 여부 검증
        boolean matchPassword = passwordEncoder.matches(requestDto.password(), findUser.getPassword());

        // 비밀번호가 일치하지 않을 경우 인증 실패 예외 발생
        if (!matchPassword) {
            throw new AuthException(AuthErrorCode.INVALID_CREDENTIALS);
        }

        return findUser;

    }
}
