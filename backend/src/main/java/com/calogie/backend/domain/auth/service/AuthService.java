package com.calogie.backend.domain.auth.service;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.calogie.backend.domain.auth.dto.request.SignupRequestDto;
import com.calogie.backend.domain.auth.dto.response.SignupResponseDto;
import com.calogie.backend.domain.user.code.UserErrorCode;
import com.calogie.backend.domain.user.entity.User;
import com.calogie.backend.domain.user.exception.UserException;
import com.calogie.backend.domain.user.repository.UserRepository;
import com.calogie.backend.global.util.ConstraintViolationUtils;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor

public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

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
}
