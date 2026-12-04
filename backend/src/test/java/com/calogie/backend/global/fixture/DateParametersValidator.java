package com.calogie.backend.global.fixture;

import java.time.LocalDate;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.constraintvalidation.SupportedValidationTarget;
import jakarta.validation.constraintvalidation.ValidationTarget;

// ValidDateParameters 어노테이션의 실제 유효성 검증 로직을 수행하는 Validator.
// 메서드에 전달된 시작일과 종료일 매개변수의 관계를 검증한다.

@SupportedValidationTarget(ValidationTarget.PARAMETERS)

public class DateParametersValidator implements ConstraintValidator<ValidDateParameters, Object[]> {

    @Override
    public boolean isValid(Object[] value, ConstraintValidatorContext context) {

        if (value == null) {
            return true;
        }

        if (value.length != 2) {
            throw new IllegalArgumentException("검증 대상 매개변수는 2개여야 합니다.");
        }

        LocalDate startDate = (LocalDate) value[0];
        LocalDate endDate = (LocalDate) value[1];

        if (startDate == null || endDate == null) {
            return true;
        }

        return !startDate.isAfter(endDate);

    }

}
