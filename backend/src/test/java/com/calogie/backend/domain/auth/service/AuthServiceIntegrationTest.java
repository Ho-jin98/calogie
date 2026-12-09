package com.calogie.backend.domain.auth.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import com.calogie.backend.domain.auth.dto.request.SignupRequestDto;
import com.calogie.backend.domain.auth.dto.response.SignupResponseDto;
import com.calogie.backend.domain.user.code.UserErrorCode;
import com.calogie.backend.domain.user.entity.User;
import com.calogie.backend.domain.user.exception.UserException;
import com.calogie.backend.domain.user.repository.UserRepository;

// 실제 AuthService와 데이터베이스를 활용하여 회원가입 동작을 검증하는 통합 테스트 클래스
// 동시 회원가입 요청에 대한 중복 방지 및 데이터 정합성 보장 여부를 검증
@SpringBootTest
@ActiveProfiles("test")
public class AuthServiceIntegrationTest {

    @Autowired
    private AuthService authService;

    @Autowired
    private UserRepository userRepository;

    // 동일한 이메일을 사용하는 두 회원가입 요청이 동시에 실행되는 상황 검증
    // 회원가입 성공 1건, 이메일 중복 실패 1건 및 최종 DB 저장 데이터 1건을 확인
    @Test
    @DisplayName("동일한 이메일로 동시에 회원가입하면 하나의 요청만 성공한다.")
    void signupWithDuplicateEmailConcurrently() throws Exception {

        // given
        String uniqueValue = UUID.randomUUID().toString();

        String email = "concurrent-" + uniqueValue + "@example.com";

        SignupRequestDto requestDto1 = new SignupRequestDto(
                "동시성테스트1-" + uniqueValue,
                email,
                "Test1234!");

        SignupRequestDto requestDto2 = new SignupRequestDto(
                "동시성테스트2-" + uniqueValue,
                email,
                "Test1234!");

        // 두 회원가입 작업을 각각의 스레드에서 실행하기 위한 스레드 풀 생성
        ExecutorService executorService = Executors.newFixedThreadPool(2);

        // 두 작업 스레드의 실행 준비 여부 확인
        CountDownLatch readyLatch = new CountDownLatch(2);

        // 두 회원가입 작업의 실행 시작 시점 제어
        CountDownLatch startLatch = new CountDownLatch(1);

        // when

        try {
            // 첫 번째 회원가입 작업을 스레드 풀에 제출하고 실행 결과를 Future로 관리
            Future<SignupResponseDto> future1 = executorService.submit(() -> {

                // 작업 스레드의 준비 완료를 알림
                readyLatch.countDown();

                // 실행 시작 신호가 전달될 때까지 대기
                startLatch.await();

                // 회원가입을 수행하고 실행 결과 반환
                return authService.signup(requestDto1);
            });

            // 두 번째 회원가입 작업을 스레드 풀에 제출하고 실행 결과를 Future로 관리
            Future<SignupResponseDto> future2 = executorService.submit(() -> {

                readyLatch.countDown();
                startLatch.await();

                return authService.signup(requestDto2);
            });

            // 두 작업 스레드가 5초 이내에 실행 준비를 마쳤는지 확인
            boolean ready = readyLatch.await(5, TimeUnit.SECONDS);
            assertTrue(ready, "작업 스레드의 실행 준비 시간이 초과되었습니다.");

            // 두 회원가입 작업에 실행 시작 신호 전달
            startLatch.countDown();

            // then

            // 회원가입 성공 및 이메일 중복 실패 건수 집계
            int successCount = 0;
            int failureCount = 0;

            // 회원가입에 성공한 사용자의 ID 저장
            Long successUserId = null;

            // 두 회원가입 작업의 Future 객체를 하나의 리스트로 구성
            List<Future<SignupResponseDto>> futures = List.of(future1, future2);

            // 각 회원가입 작업의 실행 결과를 순차적으로 확인
            for (Future<SignupResponseDto> future : futures) {

                try {

                    // 회원가입 작업의 실행 결과 조회
                    SignupResponseDto responseDto = future.get(10, TimeUnit.SECONDS);

                    // 회원가입 응답 객체 및 회원 ID 검증
                    assertNotNull(responseDto);
                    assertNotNull(responseDto.id());

                    // 성공한 회원가입 응답의 사용자 ID 저장
                    successUserId = responseDto.id();

                    // 회원가입 성공 횟수 증가
                    successCount++;

                } catch (ExecutionException e) {

                    // 작업 스레드에서 발생한 실제 원인 예외 조회
                    Throwable cause = e.getCause();

                    // 회원가입 실패 원인이 UserException인지 검증
                    assertTrue(cause instanceof UserException);

                    // 오류 코드 검증을 위해 UserException으로 타입 캐스팅
                    UserException userException = (UserException) cause;

                    // 이메일 중복에 의한 회원가입 실패인지 검증
                    assertEquals(UserErrorCode.EMAIL_ALREADY_EXISTS, userException.getErrorCode());

                    // 이메일 중복 실패 횟수 증가
                    failureCount++;
                }

            }

            // 두 회원가입 작업 중 하나만 성공하고 하나는 중복으로 실패했는지 검증
            assertEquals(1, successCount);
            assertEquals(1, failureCount);

            // 테스트에 사용한 이메일과 일치하는 사용자 데이터 조회
            List<User> users = userRepository.findAll()
                    .stream()
                    .filter(user -> email.equals(user.getEmail()))
                    .toList();

            // 실제 DB에 사용자 데이터가 한 건만 저장되었는지 검증
            assertEquals(1, users.size());

            User savedUser = users.get(0);

            // 저장된 사용자의 ID 및 이메일 검증
            assertNotNull(savedUser.getId());
            assertEquals(email, savedUser.getEmail());

            // 저장된 닉네임이 두 회원가입 요청 중 하나와 일치하는지 검증
            assertTrue(
                    requestDto1.nickname().equals(savedUser.getNickname())
                            || requestDto2.nickname().equals(savedUser.getNickname()));

            // 회원가입 응답의 사용자 ID와 실제 DB에 저장된 사용자 ID 비교
            assertEquals(successUserId, savedUser.getId());
        } finally {

            // 실행 중인 작업의 중단을 시도하고 스레드 풀 종료
            executorService.shutdownNow();

            // 모든 작업 스레드가 종료될 때까지 최대 10초간 대기
            boolean terminated = executorService.awaitTermination(10, TimeUnit.SECONDS);

            assertTrue(terminated, "작업 스레드가 정상적으로 종료되지 않았습니다.");

            // 테스트에 사용한 이메일과 일치하는 사용자 조회
            List<User> testUsers = userRepository.findAll()
                    .stream()
                    .filter(user -> email.equals(user.getEmail()))
                    .toList();

            // 테스트로 생성된 사용자 데이터 삭제
            userRepository.deleteAll(testUsers);
        }
    }

    // 동일한 닉네임을 사용하는 두 회원가입 요청이 동시에 실행되는 상황 검증
    // 회원가입 성공 1건, 닉네임 중복 실패 1건 및 최종 DB 저장 데이터 1건을 확인
    @Test
    @DisplayName("동일한 닉네임으로 동시에 회원가입하면 하나의 요청만 성공한다.")
    void signupWithDuplicateNicknameConcurrently() throws Exception {

        // given
        String uniqueValue = UUID.randomUUID().toString();

        String nickname = "동시성테스트-" + uniqueValue;

        SignupRequestDto requestDto1 = new SignupRequestDto(
                nickname,
                "concurrent1-" + uniqueValue + "@example.com",
                "Test1234!");

        SignupRequestDto requestDto2 = new SignupRequestDto(
                nickname,
                "concurrent2-" + uniqueValue + "@example.com",
                "Test1234!");

        // 두 회원가입 작업을 각각의 스레드에서 실행하기 위한 스레드 풀 생성
        ExecutorService executorService = Executors.newFixedThreadPool(2);

        // 두 작업 스레드의 실행 준비 여부 확인
        CountDownLatch readyLatch = new CountDownLatch(2);

        // 두 회원가입 작업의 실행 시작 시점 제어
        CountDownLatch startLatch = new CountDownLatch(1);

        // when

        try {

            // 첫 번째 회원가입 작업을 스레드 풀에 제출하고 실행 결과를 Future로 관리
            Future<SignupResponseDto> future1 = executorService.submit(() -> {

                readyLatch.countDown();
                startLatch.await();

                return authService.signup(requestDto1);
            });

            // 두 번째 회원가입 작업을 스레드 풀에 제출하고 실행 결과를 Future로 관리
            Future<SignupResponseDto> future2 = executorService.submit(() -> {

                readyLatch.countDown();
                startLatch.await();

                return authService.signup(requestDto2);
            });

            // 두 작업 스레드가 5초 이내에 실행 준비를 마쳤는지 확인
            boolean ready = readyLatch.await(5, TimeUnit.SECONDS);
            assertTrue(ready, "작업 스레드의 실행 준비 시간이 초과되었습니다.");

            // 두 회원가입 작업에 실행 시작 신호 전달
            startLatch.countDown();

            // then

            // 회원가입 성공 및 닉네임 중복 실패 건수 집계
            int successCount = 0;
            int failureCount = 0;

            // 회원가입에 성공한 사용자의 ID 저장
            Long successUserId = null;

            // 두 회원가입 작업의 Future 객체를 하나의 리스트로 구성
            List<Future<SignupResponseDto>> futures = List.of(future1, future2);

            // 각 회원가입 작업의 실행 결과를 순차적으로 확인
            for (Future<SignupResponseDto> future : futures) {

                try {

                    // 회원가입 작업의 실행 결과 조회
                    SignupResponseDto responseDto = future.get(10, TimeUnit.SECONDS);

                    // 회원가입 응답 객체 및 회원 ID 검증
                    assertNotNull(responseDto);
                    assertNotNull(responseDto.id());

                    // 성공한 회원가입 응답의 사용자 ID 저장
                    successUserId = responseDto.id();

                    // 회원가입 성공 횟수 증가
                    successCount++;
                } catch (ExecutionException e) {

                    // 작업 스레드에서 발생한 실제 원인 예외 조회
                    Throwable cause = e.getCause();

                    // 회원가입 실패 원인이 UserException인지 검증
                    assertTrue(cause instanceof UserException);

                    // 오류 코드 검증을 위해 UserException으로 타입 캐스팅
                    UserException userException = (UserException) cause;

                    // 닉네임 중복에 의한 회원가입 실패인지 검증
                    assertEquals(UserErrorCode.NICKNAME_ALREADY_EXISTS, userException.getErrorCode());

                    // 닉네임 중복 실패 횟수 증가
                    failureCount++;
                }
            }

            // 두 회원가입 작업 중 하나만 성공하고 하나는 중복으로 실패했는지 검증
            assertEquals(1, successCount);
            assertEquals(1, failureCount);

            // 테스트에 사용한 닉네임과 일치하는 사용자 데이터 조회
            List<User> users = userRepository.findAll()
                    .stream()
                    .filter(user -> nickname.equals(user.getNickname()))
                    .toList();

            // 실제 DB에 사용자 데이터가 한 건만 저장되었는지 검증
            assertEquals(1, users.size());

            User savedUser = users.get(0);

            // 저장된 사용자의 ID 및 닉네임 검증
            assertNotNull(savedUser.getId());
            assertEquals(nickname, savedUser.getNickname());

            // 저장된 이메일이 두 회원가입 요청 중 하나와 일치하는지 검증
            assertTrue(
                    requestDto1.email().equals(savedUser.getEmail())
                            || requestDto2.email().equals(savedUser.getEmail()));

            // 회원가입 응답의 사용자 ID와 실제 DB에 저장된 사용자 ID 비교
            assertEquals(successUserId, savedUser.getId());

        } finally {

            // 실행 중인 작업의 중단을 시도하고 스레드 풀 종료
            executorService.shutdownNow();

            // 모든 작업 스레드가 종료될 때까지 최대 10초간 대기
            boolean terminated = executorService.awaitTermination(10, TimeUnit.SECONDS);

            assertTrue(terminated, "작업 스레드가 정상적으로 종료되지 않았습니다.");

            // 테스트에 사용한 닉네임과 일치하는 사용자 조회
            List<User> testUsers = userRepository.findAll()
                    .stream()
                    .filter(user -> nickname.equals(user.getNickname()))
                    .toList();

            // 테스트로 생성된 사용자 데이터 삭제
            userRepository.deleteAll(testUsers);
        }
    }
}
