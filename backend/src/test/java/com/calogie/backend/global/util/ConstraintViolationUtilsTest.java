package com.calogie.backend.global.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.sql.SQLException;

import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

public class ConstraintViolationUtilsTest {

    // 내부 원인 예외에서 이메일 UNIQUE 제약조건 이름을 추출하는지 검증
    // 스키마 이름을 포함한 제약조건을 전달하여 정규화된 이름이 반환되는지 확인
    @Test
    @DisplayName("이메일 제약조건 이름에서 스키마 이름을 제거하여 반환해야 한다.")
    void extractEmailConstraintName() {

        // given

        // SQL 예외 객체 생성
        SQLException sqlException = new SQLException("UNIQUE 제약조건 위반");

        // ConstraintViolationException -> Hibernate의 DB 제약조건 위반시 발생하는 예외
        // Hibernate의 DB 제약조건 위반 예외 객체 생성
        ConstraintViolationException constraintException = new ConstraintViolationException(
                "제약조건 위반",
                sqlException,
                "CALOGIE_TEST.UK_USERS_EMAIL");

        // DataIntegrityViolationException -> Spring의 데이터 무결성 위반시 발생하는 예외
        // Spring의 데이터 무결성 위반 예외 객체 생성
        DataIntegrityViolationException exception = new DataIntegrityViolationException(
                "데이터 무결성 위반",
                constraintException);

        // when
        String constraintName = ConstraintViolationUtils.extractConstraintName(exception);

        // then
        assertEquals("UK_USERS_EMAIL", constraintName);
    }

    // 내부 원인 예외에서 닉네임 UNIQUE 제약조건 이름을 추출하는지 검증
    // 스키마 이름을 포함한 제약조건을 전달하여 정규화된 이름이 반환되는지 확인
    @Test
    @DisplayName("닉네임 제약조건 이름에서 스키마 이름을 제거하여 반환해야 한다.")
    void extractNicknameConstraintName() {

        // given
        SQLException sqlException = new SQLException("UNIQUE 제약조건 위반");

        ConstraintViolationException constraintException = new ConstraintViolationException(
                "제약조건 위반",
                sqlException,
                "CALOGIE_TEST.UK_USERS_NICKNAME");

        DataIntegrityViolationException exception = new DataIntegrityViolationException(
                "데이터 무결성 위반",
                constraintException);

        // when
        String constraintName = ConstraintViolationUtils.extractConstraintName(exception);

        // then
        assertEquals("UK_USERS_NICKNAME", constraintName);
    }

    // 여러 단계로 감싸진 내부 원인 예외에서 DB 제약조건 이름을 추출하는지 검증
    // 중간에 RuntimeException을 추가하여 반복적인 원인 예외 탐색이 정상적으로 동작하는지 확인
    @Test
    @DisplayName("여러 단계로 감싸진 원인 예외에서도 제약조건 이름을 추출해야 한다.")
    void extractNestedConstraintName() {

        // given
        SQLException sqlException = new SQLException("UNIQUE 제약조건 위반");

        ConstraintViolationException constraintException = new ConstraintViolationException(
                "제약조건 위반",
                sqlException,
                "UK_USERS_EMAIL");

        RuntimeException nestedException = new RuntimeException(
                "중간 원인 예외",
                constraintException);

        DataIntegrityViolationException exception = new DataIntegrityViolationException(
                "데이터 무결성 위반",
                nestedException);

        // when
        String constraintName = ConstraintViolationUtils.extractConstraintName(exception);

        // then
        assertEquals("UK_USERS_EMAIL", constraintName);
    }

    // 스키마 이름이 포함되지 않은 DB 제약조건 이름의 처리 결과를 검증
    // 정규화 과정에서 기존 제약조건 이름이 변경되지 않고 그대로 반환되는지 확인
    @Test
    @DisplayName("스키마 이름이 없는 제약조건은 기존 이름을 그대로 반환해야 한다.")
    void extractConstraintNameWithoutSchema() {

        // given
        SQLException sqlException = new SQLException("UNIQUE 제약조건 위반");

        ConstraintViolationException constraintException = new ConstraintViolationException(
                "제약조건 위반",
                sqlException,
                "UK_USERS_EMAIL");

        DataIntegrityViolationException exception = new DataIntegrityViolationException(
                "데이터 무결성 위반",
                constraintException);

        // when
        String constraintName = ConstraintViolationUtils.extractConstraintName(exception);

        // then
        assertEquals("UK_USERS_EMAIL", constraintName);
    }

    // Hibernate의 제약조건 위반 예외에서 제약조건 이름을 확인할 수 없는 경우 검증
    // 제약조건 이름이 null이어도 추가 예외가 발생하지 않고 null을 반환하는지 확인
    @Test
    @DisplayName("제약조건 이름을 확인할 수 없는 경우 null을 반환해야 한다.")
    void extractNullConstraintName() {

        // given
        SQLException sqlException = new SQLException("UNIQUE 제약조건 위반");

        ConstraintViolationException constraintException = new ConstraintViolationException(
                "제약조건 위반",
                sqlException,
                null);

        DataIntegrityViolationException exception = new DataIntegrityViolationException(
                "데이터 무결성 위반",
                constraintException);

        // when
        String constraintName = ConstraintViolationUtils.extractConstraintName(exception);

        // then
        assertNull(constraintName);
    }

    // 내부 원인 예외에 Hibernate의 제약조건 위반 예외가 존재하지 않는 경우 검증
    // 모든 원인 예외를 탐색한 이후 null을 반환하는지 확인
    @Test
    @DisplayName("제약조건 위반 예외가 존재하지 않는 경우 null을 반환해야 한다.")
    void extractConstraintNameFromUnrelatedException() {

        // given
        SQLException sqlException = new SQLException("SQL 실행 오류");

        RuntimeException nestedException = new RuntimeException(
                "중간 원인 예외",
                sqlException);

        DataIntegrityViolationException exception = new DataIntegrityViolationException(
                "데이터 무결성 위반",
                nestedException);

        // when
        String constraintName = ConstraintViolationUtils.extractConstraintName(exception);

        // then
        assertNull(constraintName);
    }

    // 전달받은 예외 객체 자체가 null인 경우의 처리 결과를 검증
    // 추가 예외가 발생하지 않고 null을 반환하는지 확인
    @Test
    @DisplayName("전달받은 예외가 null인 경우 null을 반환해야 한다.")
    void extractConstraintNameFromNull() {

        // given
        Throwable e = null;

        // when
        String constraintName = ConstraintViolationUtils.extractConstraintName(e);

        // then
        assertNull(constraintName);
    }
}
