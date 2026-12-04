package com.calogie.backend.global.fixture;

import java.time.LocalDate;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

// ValidDateRange 어노테이션의 실제 유효성 검증 로직을 수행하는 Validator.
// 시작일과 종료일의 관계를 검사하여 객체 수준의 유효성을 판단한다.

public class DateRangeValidator implements ConstraintValidator<ValidDateRange, TestObjectValidationRequestDto> {

    @Override
    public boolean isValid(TestObjectValidationRequestDto value, ConstraintValidatorContext context) {

        if (value == null) {
            return true;
        }

        LocalDate startDate = value.getStartDate();
        LocalDate endDate = value.getEndDate();

        if (startDate == null || endDate == null) {
            return true;
        }

        return !startDate.isAfter(endDate);
    }

}
