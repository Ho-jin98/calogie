package com.calogie.backend.domain.auth.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.sql.SQLException;

import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import com.calogie.backend.domain.auth.dto.request.SignupRequestDto;
import com.calogie.backend.domain.auth.dto.response.SignupResponseDto;
import com.calogie.backend.domain.user.code.UserErrorCode;
import com.calogie.backend.domain.user.entity.User;
import com.calogie.backend.domain.user.exception.UserException;
import com.calogie.backend.domain.user.repository.UserRepository;

// 회원가입 비즈니스 로직 및 중복 예외 처리 검증을 위한 단위 테스트

@ExtendWith(MockitoExtension.class)
public class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private AuthService authService;

    // 정상적인 회원가입 요청 시 비밀번호 해시 처리 및 회원 저장 여부 검증
    // 저장된 회원의 ID를 포함한 응답 DTO가 반환되는지 확인
    @Test
    @DisplayName("정상적인 회원가입 요청 시 비밀번호는 해시 처리가 되어야 하고, 저장된 회원 ID를 포함한 응답이 반환되어야 한다.")
    void signupSuccess() {

        // given

        // 정상적인 회원가입 요청을 가정한 테스트 데이터 생성
        SignupRequestDto requestDto = new SignupRequestDto(
                "테스트유저",
                "test@example.com",
                "Test1234!");

        // PasswordEncoder가 반환할 가상의 해시 문자열
        String encodedPassword = "encodedPassword";

        // 이메일과 닉네임이 중복되지 않는 상황을 가정
        when(userRepository.existsByEmail(requestDto.email())).thenReturn(false);
        when(userRepository.existsByNickname(requestDto.nickname())).thenReturn(false);

        // 평문 비밀번호 전달 시 가상의 해시 문자열을 반환하도록 설정
        when(passwordEncoder.encode(requestDto.password())).thenReturn(encodedPassword);

        // DB에 저장이 완료된 회원을 가정하여 반환용 객체 생성
        // 실제 DB를 사용하지 않으므로 Reflection을 통해 ID를 직접 설정
        User savedUser = User.create(requestDto.email(), requestDto.nickname(), encodedPassword);
        ReflectionTestUtils.setField(savedUser, "id", 1L);

        // Service 내부에서 생성한 User 객체가 전달되면 savedUser를 반환하도록 설정
        // any(User.class)는 User 타입의 null이 아닌 모든 객체를 매칭
        when(userRepository.saveAndFlush(any(User.class))).thenReturn(savedUser);

        // when
        SignupResponseDto responseDto = authService.signup(requestDto);

        // then

        // 저장된 회원의 ID가 응답 DTO에 정상적으로 포함되었는지 검증
        assertNotNull(responseDto);
        assertEquals(1L, responseDto.id());

        // 회원가입 과정에서 중복 검사 및 비밀번호 해시 처리가 호출되었는지 검증
        verify(userRepository, times(1)).existsByEmail(requestDto.email());
        verify(userRepository, times(1)).existsByNickname(requestDto.nickname());
        verify(passwordEncoder, times(1)).encode(requestDto.password());

        // Service 내부에서 생성하여 Repository에 전달한 실제 User 객체 캡처
        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).saveAndFlush(userCaptor.capture());
        User capturedUser = userCaptor.getValue();

        // 저장 요청에 전달된 회원 정보와 해시 처리된 비밀번호 검증
        assertEquals(requestDto.email(), capturedUser.getEmail());
        assertEquals(requestDto.nickname(), capturedUser.getNickname());
        assertEquals(encodedPassword, capturedUser.getPassword());
    }

    // 이미 사용 중인 이메일로 회원가입 요청 시 중복 예외 발생 여부 검증
    // 예외 발생 이후 닉네임 검사, 비밀번호 해시 및 회원 저장이 수행되지 않는지 확인
    @Test
    @DisplayName("이미 사용 중인 이메일로 회원가입하면 이메일 중복 예외가 발생한다.")
    void signupDuplicateEmail() {

        // given
        SignupRequestDto requestDto = new SignupRequestDto(
                "테스트유저",
                "test2@example.com",
                "Test1234!");

        // 이메일이 이미 존재하는 상황을 가정
        when(userRepository.existsByEmail(requestDto.email())).thenReturn(true);

        // when
        UserException exception = assertThrows(
                UserException.class,
                () -> authService.signup(requestDto));

        // then

        assertEquals(UserErrorCode.EMAIL_ALREADY_EXISTS, exception.getErrorCode());

        verify(userRepository, times(1)).existsByEmail(requestDto.email());
        verify(userRepository, never()).existsByNickname(any());
        verifyNoInteractions(passwordEncoder);
        verify(userRepository, never()).saveAndFlush(any());
    }

    // 이미 사용 중인 닉네임으로 회원가입 요청 시 중복 예외 발생 여부 검증
    // 이메일 검사는 통과하지만 비밀번호 해시 및 회원 저장이 수행되지 않는지 확인
    @Test
    @DisplayName("이미 사용 중인 닉네임으로 회원가입하면 닉네임 중복 예외가 발생한다.")
    void signupDuplicateNickname() {

        // given

        SignupRequestDto requestDto = new SignupRequestDto(
                "테스트유저",
                "test3@example.com",
                "Test1234!");

        // 이메일은 중복되지 않지만 닉네임은 이미 존재하는 상황을 가정
        when(userRepository.existsByEmail(requestDto.email())).thenReturn(false);
        when(userRepository.existsByNickname(requestDto.nickname())).thenReturn(true);

        // when
        UserException exception = assertThrows(
                UserException.class,
                () -> authService.signup(requestDto));

        // then
        assertEquals(UserErrorCode.NICKNAME_ALREADY_EXISTS, exception.getErrorCode());

        verify(userRepository, times(1)).existsByEmail(requestDto.email());
        verify(userRepository, times(1)).existsByNickname(requestDto.nickname());

        verifyNoInteractions(passwordEncoder);
        verify(userRepository, never()).saveAndFlush(any());
    }

    // 사전 중복 검사 통과 이후 이메일 UNIQUE 제약조건 위반 발생 상황 검증
    // DB 제약조건 위반 예외가 이메일 중복 비즈니스 예외로 변환되는지 확인
    @Test
    @DisplayName("회원 저장 시 이메일 UNIQUE 제약조건을 위반하면 이메일 중복 예외가 발생한다.")
    void signupDuplicateEmailConstraintViolation() {

        // given
        SignupRequestDto requestDto = new SignupRequestDto(
                "테스트유저",
                "test4@example.com",
                "Test1234!");

        String encodedPassword = "encodedPassword";

        when(userRepository.existsByEmail(requestDto.email())).thenReturn(false);
        when(userRepository.existsByNickname(requestDto.nickname())).thenReturn(false);
        when(passwordEncoder.encode(requestDto.password())).thenReturn(encodedPassword);

        SQLException sqlException = new SQLException("UNIQUE 제약조건 위반");

        ConstraintViolationException constraintException = new ConstraintViolationException(
                "제약조건 위반",
                sqlException,
                "CALOGIE_TEST.UK_USERS_EMAIL");

        DataIntegrityViolationException dataIntegrityViolationException = new DataIntegrityViolationException(
                "데이터 무결성 위반",
                constraintException);

        when(userRepository.saveAndFlush(any(User.class))).thenThrow(dataIntegrityViolationException);

        // when
        UserException userException = assertThrows(
                UserException.class,
                () -> authService.signup(requestDto));

        // then
        assertEquals(UserErrorCode.EMAIL_ALREADY_EXISTS, userException.getErrorCode());

        verify(userRepository, times(1)).existsByEmail(requestDto.email());
        verify(userRepository, times(1)).existsByNickname(requestDto.nickname());
        verify(passwordEncoder, times(1)).encode(requestDto.password());
        verify(userRepository, times(1)).saveAndFlush(any(User.class));
    }

    // 사전 중복 검사 통과 이후 닉네임 UNIQUE 제약조건 위반 발생 상황 검증
    // DB 제약조건 위반 예외가 닉네임 중복 비즈니스 예외로 변환되는지 확인
    @Test
    @DisplayName("회원 저장 시 닉네임 UNIQUE 제약조건을 위반하면 닉네임 중복 예외가 발생한다.")
    void signupDuplicateNicknameConstraintViolation() {

        // given
        SignupRequestDto requestDto = new SignupRequestDto(
                "테스트유저",
                "test5@example.com",
                "Test1234!");

        String encodedPassword = "encodedPassword";

        when(userRepository.existsByEmail(requestDto.email())).thenReturn(false);
        when(userRepository.existsByNickname(requestDto.nickname())).thenReturn(false);
        when(passwordEncoder.encode(requestDto.password())).thenReturn(encodedPassword);

        SQLException sqlException = new SQLException("UNIQUE 제약조건 위반");

        ConstraintViolationException constraintException = new ConstraintViolationException(
                "제약조건 위반",
                sqlException,
                "CALOGIE_TEST.UK_USERS_NICKNAME");

        DataIntegrityViolationException dataIntegrityViolationException = new DataIntegrityViolationException(
                "무결성 위반",
                constraintException);

        when(userRepository.saveAndFlush(any(User.class))).thenThrow(dataIntegrityViolationException);

        // when
        UserException userException = assertThrows(
                UserException.class,
                () -> authService.signup(requestDto));

        // then
        assertEquals(UserErrorCode.NICKNAME_ALREADY_EXISTS, userException.getErrorCode());

        verify(userRepository, times(1)).existsByEmail(requestDto.email());
        verify(userRepository, times(1)).existsByNickname(requestDto.nickname());
        verify(passwordEncoder, times(1)).encode(requestDto.password());
        verify(userRepository, times(1)).saveAndFlush(any(User.class));
    }

    // 회원 저장 시 처리 대상으로 정의하지 않은 DB 제약조건 위반 발생 상황 검증
    // 비즈니스 예외로 변환하지 않고 기존 예외를 그대로 전파하는지 확인
    @Test
    @DisplayName("알 수 없는 DB 제약조건 위반 발생 시 기존 예외를 그대로 전파한다.")
    void signupUnknownConstraintViolation() {

        // given
        SignupRequestDto requestDto = new SignupRequestDto(
                "테스트유저",
                "test6@example.com",
                "Test1234!");

        String encodedPassword = "encodedPassword";

        when(userRepository.existsByEmail(requestDto.email())).thenReturn(false);
        when(userRepository.existsByNickname(requestDto.nickname())).thenReturn(false);
        when(passwordEncoder.encode(requestDto.password())).thenReturn(encodedPassword);

        SQLException sqlException = new SQLException("제약조건 위반");

        ConstraintViolationException constraintException = new ConstraintViolationException(
                "제약조건 위반",
                sqlException,
                "CALOGIE_TEST.UK_UNKNOWN");

        DataIntegrityViolationException dataIntegrityViolationException = new DataIntegrityViolationException(
                "무결성 위반",
                constraintException);

        when(userRepository.saveAndFlush(any(User.class))).thenThrow(dataIntegrityViolationException);

        // when
        DataIntegrityViolationException exception = assertThrows(
                DataIntegrityViolationException.class,
                () -> authService.signup(requestDto));

        // then
        assertSame(dataIntegrityViolationException, exception);

        verify(userRepository, times(1)).existsByEmail(requestDto.email());
        verify(userRepository, times(1)).existsByNickname(requestDto.nickname());
        verify(passwordEncoder, times(1)).encode(requestDto.password());
        verify(userRepository, times(1)).saveAndFlush(any(User.class));
    }

    // 회원 저장 시 DB 제약조건 이름을 추출할 수 없는 상황 검증
    // NullPointerException이나 비즈니스 예외로 변환되지 않고 기존 예외가 전파되는지 확인
    @Test
    @DisplayName("DB 제약조건 이름을 추출할 수 없는 경우 기존 예외를 그대로 전파한다.")
    void signupNullConstraintViolation() {

        // given
        SignupRequestDto requestDto = new SignupRequestDto(
                "테스트유저",
                "test6@example.com",
                "Test1234!");

        String encodedPassword = "encodedPassword";

        when(userRepository.existsByEmail(requestDto.email())).thenReturn(false);
        when(userRepository.existsByNickname(requestDto.nickname())).thenReturn(false);
        when(passwordEncoder.encode(requestDto.password())).thenReturn(encodedPassword);

        SQLException sqlException = new SQLException("제약조건 위반");

        ConstraintViolationException constraintException = new ConstraintViolationException(
                "제약조건 위반",
                sqlException,
                null);

        DataIntegrityViolationException dataIntegrityViolationException = new DataIntegrityViolationException(
                "무결성 위반",
                constraintException);

        when(userRepository.saveAndFlush(any(User.class))).thenThrow(dataIntegrityViolationException);

        // when
        DataIntegrityViolationException exception = assertThrows(
                DataIntegrityViolationException.class,
                () -> authService.signup(requestDto));

        // then
        assertSame(dataIntegrityViolationException, exception);

        verify(userRepository, times(1)).existsByEmail(requestDto.email());
        verify(userRepository, times(1)).existsByNickname(requestDto.nickname());
        verify(passwordEncoder, times(1)).encode(requestDto.password());
        verify(userRepository, times(1)).saveAndFlush(any(User.class));
    }

}
