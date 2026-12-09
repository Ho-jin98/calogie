package com.calogie.backend.security.fixture;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// Spring Security의 공통 접근 제어 정책을 독립적으로 검증하기 위한 테스트 전용 Controller
// 실제 비즈니스 API의 구현 여부 및 비즈니스 로직에 의존하지 않고,
// SecurityFilterChain에 의한 요청의 접근 허용 및 차단 여부를 검증하기 위해 사용
@RestController
@RequestMapping("/test/security")
public class SecurityTestController {

    // 보호 경로에 대한 GET 요청 처리
    @GetMapping("/protected")
    public String getProtectedResource() {
        return "success";
    }

    // 보호 경로에 대한 POST 요청 처리
    @PostMapping("/protected")
    public String postProtectedResource() {
        return "success";
    }

}
