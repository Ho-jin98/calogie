package com.calogie.backend.global.util;

import org.hibernate.exception.ConstraintViolationException;

public final class ConstraintViolationUtils {

    // 유틸리티 클래스의 인스턴스 생성 방지
    private ConstraintViolationUtils() {

    }

    // 전달받은 예외부터 내부 원인 예외까지 순차적으로 탐색하여 DB 제약조건 이름을 추출
    // Hibernate의 ConstraintViolationException을 찾으면 스키마 이름을 제거한 제약조건 이름을 반환
    // 제약조건 위반 예외를 찾지 못하거나 이름을 확인할 수 없는 경우 null 반환
    public static String extractConstraintName(Throwable e) {

        // 전달받은 예외를 최초 탐색 대상으로 지정
        Throwable cause = e;

        // 탐색할 예외가 존재하는 동안 반복
        while (cause != null) {

            // 현재 예외가 Hibernate의 DB 제약조건 위반 예외인지 확인
            if (cause instanceof ConstraintViolationException constraintViolationException) {
                // 위반한 DB 제약조건 이름을 추출하고 정규화하여 반환
                return normalizeConstraintName(
                        constraintViolationException.getConstraintName());
            }

            // 현재 예외의 내부 원인 예외를 가져와 다음 탐색 대상으로 지정
            cause = cause.getCause();
        }

        // 제약조건 위반 예외를 찾지 못한 경우 null 반환
        return null;
    }

    // DB 제약조건 이름에 포함된 스키마 이름을 제거하여 정규화
    // 스키마 이름이 없는 경우 기존 제약조건 이름을 그대로 반환
    private static String normalizeConstraintName(String constraintName) {

        // 제약조건 이름을 확인할 수 없는 경우 null 반환
        if (constraintName == null) {
            return null;
        }

        // 스키마 이름과 제약조건 이름을 구분하는 마지막 점(.)의 위치 확인
        int lastDotIndex = constraintName.lastIndexOf('.');

        // 마지막 점(.) 이후의 제약조건 이름만 추출하여 반환
        // 점이 존재하지 않으면 lastDotIndex가 -1이므로 전체 문자열 반환
        return constraintName.substring(lastDotIndex + 1);

    }

}
