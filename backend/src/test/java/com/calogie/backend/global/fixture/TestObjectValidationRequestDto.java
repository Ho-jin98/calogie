package com.calogie.backend.global.fixture;

import java.time.LocalDate;

import jakarta.validation.constraints.Min;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@ValidDateRange

// DTO 객체 수준의 유효성 검증 실패 상황을 재현하기 위한 테스트 전용 DTO.
// 시작일과 종료일의 관계를 검증하여 ObjectError 발생을 유도하는 데 사용한다.

public class TestObjectValidationRequestDto {

    private LocalDate startDate;

    private LocalDate endDate;

    // 메서드 수준 유효성 검증에서 FieldError 발생을 유도하기 위한 테스트용 필드.
    // @Min은 null을 허용하므로 기존 객체 수준 유효성 검증 테스트에는 영향을 주지 않는다.
    @Min(value = 0, message = "페이지 번호는 0 이상이어야 합니다.")
    private Integer page;

}
