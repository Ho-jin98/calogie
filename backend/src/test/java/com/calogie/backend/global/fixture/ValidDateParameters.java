package com.calogie.backend.global.fixture;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

// 메서드의 시작일과 종료일 매개변수 간의 관계를 검증하기 위한 커스텀 어노테이션.
// 교차 매개변수 수준의 유효성 검증을 수행하도록 정의한다.

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = DateParametersValidator.class)

public @interface ValidDateParameters {

    String message() default "시작일은 종료일보다 늦을 수 없습니다.";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

}
