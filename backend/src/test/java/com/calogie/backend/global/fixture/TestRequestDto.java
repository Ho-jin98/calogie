package com.calogie.backend.global.fixture;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter

// Spring MVC의 요청 Body 변환 과정을 검증하기 위한 테스트 전용 DTO.
// 서로 다른 타입의 필드를 정의하여 JSON 파싱 오류 및
// 역직렬화 과정에서의 필드 타입 변환 실패를 테스트하는 데 사용한다.

public class TestRequestDto {

    private String name;

    private Integer age;

}
