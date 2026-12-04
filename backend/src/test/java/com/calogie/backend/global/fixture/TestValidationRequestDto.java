package com.calogie.backend.global.fixture;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter

// DTO 필드의 유효성 검증 실패 상황을 재현하기 위한 테스트 전용 DTO.
// 필수 입력값 누락 및 최솟값 위반에 대한 상세 오류 응답을 검증하는 데 사용한다.

public class TestValidationRequestDto {

    @NotBlank(message = "이름은 필수입니다.")
    private String name;

    @NotNull(message = "나이는 필수입니다.")
    @Min(value = 1, message = "나이는 1 이상이어야 합니다.")
    private Integer age;

}
