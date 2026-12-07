package com.calogie.backend.domain.user.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import com.calogie.backend.domain.user.entity.User;

@SpringBootTest
@ActiveProfiles("test")
@Transactional

public class UserRepositoryIntegrationTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    // 테스트 전용 Oracle DB에 정상적으로 연결되는지 검증
    // 현재 접속한 스키마를 조회하여 CALOGIE_TEST인지 확인
    @Test
    @DisplayName("테스트 전용 Oracle DB에 정상적으로 연결되어야 한다.")
    void connectToTestDatabase() {

        // given
        String sql = "SELECT SYS_CONTEXT('USERENV', 'CURRENT_SCHEMA') FROM DUAL";

        // when
        String currentSchema = jdbcTemplate.queryForObject(sql, String.class);

        // then
        assertEquals("CALOGIE_TEST", currentSchema);
    }

    // 동일한 이메일을 가진 사용자 중복 저장 시 DB 제약조건 위반 여부 검증
    // 닉네임은 서로 다르게 설정하여 이메일 UNIQUE 제약조건만 위반하도록 구성
    @Test
    @DisplayName("동일한 이메일을 가진 사용자를 저장하면 데이터 무결성 위반 예외가 발생해야 한다.")
    void duplicateEmailConstraintViolation() {

        // given
        User firstUser = User.create(
                "test@example.com",
                "테스트사용자1",
                "encodedPassword");

        User secondUser = User.create(
                "test@example.com",
                "테스트사용자2",
                "encodedPassword");

        userRepository.saveAndFlush(firstUser);

        // when
        DataIntegrityViolationException exception = assertThrows(
                DataIntegrityViolationException.class,
                () -> userRepository.saveAndFlush(secondUser));

        // then
        ConstraintViolationException constraintException = findConstraintViolationException(exception);

        // Hibernate의 DB 제약조건 위반 예외가 존재하는지 검증
        assertNotNull(constraintException);

        // 위반한 제약조건 이름이 이메일 UNIQUE 제약조건과 일치하는지 검증
        assertEquals(
                "CALOGIE_TEST.UK_USERS_EMAIL",
                constraintException.getConstraintName());
    }

    // 동일한 닉네임을 가진 사용자 중복 저장 시 DB 제약조건 위반 여부 검증
    // 이메일은 서로 다르게 설정하여 닉네임 UNIQUE 제약조건만 위반하도록 구성
    @Test
    @DisplayName("동일한 닉네임을 가진 사용자를 저장하면 데이터 무결성 위반 예외가 발생해야 한다.")
    void duplicateNicknameConstraintViolation() {

        // given
        User firstUser = User.create(
                "test1@example.com",
                "테스트사용자1",
                "encodedPassword");

        User secondUser = User.create(
                "test2@example.com",
                "테스트사용자1",
                "encodedPassword");

        userRepository.saveAndFlush(firstUser);

        // when
        DataIntegrityViolationException exception = assertThrows(
                DataIntegrityViolationException.class,
                () -> userRepository.saveAndFlush(secondUser));

        // then
        ConstraintViolationException constraintException = findConstraintViolationException(exception);

        // Hibernate의 DB 제약조건 위반 예외가 존재하는지 검증
        assertNotNull(constraintException);

        // 위반한 제약조건 이름이 닉네임 UNIQUE 제약조건과 일치하는지 검증
        assertEquals(
                "CALOGIE_TEST.UK_USERS_NICKNAME",
                constraintException.getConstraintName());
    }

    // 내부 원인 예외를 순차적으로 탐색하여 Hibernate의 제약조건 위반 예외를 반환
    // 해당 예외를 찾지 못한 경우 null 반환
    private ConstraintViolationException findConstraintViolationException(Throwable e) {

        Throwable cause = e;

        while (cause != null) {

            if (cause instanceof ConstraintViolationException constraintException) {
                return constraintException;
            }

            cause = cause.getCause();
        }

        return null;
    }

}
