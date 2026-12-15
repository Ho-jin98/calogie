package com.calogie.backend.security.refresh.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import com.calogie.backend.domain.user.entity.User;
import com.calogie.backend.domain.user.repository.UserRepository;
import com.calogie.backend.global.util.ConstraintViolationUtils;
import com.calogie.backend.security.refresh.entity.RefreshToken;

import jakarta.persistence.EntityManager;

// RefreshToken 엔터티의 DB 매핑 및 Repository 동작 검증
// 실제 Oracle 테스트 DB를 이용하여 저장, 조회, 삭제 및 제약조건 확인
@SpringBootTest
@ActiveProfiles("test")
@Transactional
public class RefreshTokenRepositoryIntegrationTest {

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private Clock clock;

    private User user;

    // 각 테스트 실행 전 공통 사용자 데이터 준비
    // DB에 저장된 User 객체를 클래스 필드에 할당
    @BeforeEach
    void setUp() {

        User createUser = User.create(
                "refresh-test@example.com",
                "리프레시토큰테스트",
                "encodedPassword");

        this.user = userRepository.saveAndFlush(createUser);
    }

    // RefreshToken의 정상적인 DB 저장 여부 검증
    // DB에서 다시 조회한 엔터티의 식별자, 사용자 및 토큰 정보 확인
    @Test
    @DisplayName("Refresh Token은 DB에 정상적으로 저장되어야 한다.")
    void saveRefreshToken() {

        // given

        // SHA-256 해시값을 가정한 64자의 테스트 문자열 생성
        String tokenHash = "a".repeat(64);

        // 테스트 실행 시점에 영향을 받지 않도록 기준 시각 고정
        LocalDateTime now = LocalDateTime.of(2026, 12, 14, 12, 0);

        // Refresh Token 만료 시각 및 최대 세션 만료 시각 설정
        LocalDateTime expiresAt = now.plusDays(14);
        LocalDateTime sessionExpiresAt = now.plusDays(30);

        // 공통 사용자 정보 및 토큰 정보를 이용하여 엔터티 생성
        RefreshToken initialRefreshToken = RefreshToken.create(
                user, tokenHash, expiresAt, sessionExpiresAt);

        // when

        // RefreshToken 저장 및 INSERT SQL 반영
        RefreshToken savedRefreshToken = refreshTokenRepository.saveAndFlush(initialRefreshToken);

        // DB에서 생성된 식별자 확보
        Long initialRefreshTokenId = savedRefreshToken.getId();

        // 영속성 컨텍스트를 초기화하여 1차 캐시 제거
        entityManager.clear();

        // 저장된 식별자를 기준으로 RefreshToken 다시 조회
        RefreshToken findRefreshToken = refreshTokenRepository.findById(initialRefreshTokenId).orElseThrow();

        // then

        // 조회된 RefreshToken의 식별자 검증
        assertThat(findRefreshToken).isNotNull();
        assertThat(findRefreshToken.getId()).isNotNull();
        assertThat(findRefreshToken.getId()).isEqualTo(initialRefreshTokenId);

        // 저장된 RefreshToken의 소유 사용자 검증
        assertThat(findRefreshToken.getUser().getId()).isEqualTo(user.getId());

        // 저장된 해시값 및 만료 시각 검증
        assertThat(findRefreshToken.getTokenHash()).isEqualTo(tokenHash);
        assertThat(findRefreshToken.getExpiresAt()).isEqualTo(expiresAt);
        assertThat(findRefreshToken.getSessionExpiresAt()).isEqualTo(sessionExpiresAt);
    }

    // JPA Auditing을 통한 생성 시각 자동 관리 검증
    // 저장 전에는 null이며 DB 저장 이후 생성 시각이 존재하는지 확인
    @Test
    @DisplayName("Refresh Token 저장 시 생성 시각이 자동으로 설정되어야 한다.")
    void createdAtIsAutomaticallyGenerated() {

        // given
        RefreshToken refreshToken = createRefreshToken("a".repeat(64));

        // DB 저장 이전에는 생성 시각이 설정되지 않았는지 검증
        assertThat(refreshToken.getCreatedAt()).isNull();

        // when

        // 엔터티 저장 직전의 UTC 기준 시각 조회
        // Java와 DB의 시간 정밀도 차이를 고려하여 비교 범위의 시작값을 초 단위로 설정
        LocalDateTime before = LocalDateTime.now(clock)
                .truncatedTo(ChronoUnit.SECONDS);

        RefreshToken savedRefreshToken = refreshTokenRepository.saveAndFlush(refreshToken);

        // 엔터티 저장 직후의 UTC 기준 시각 조회
        // DB 저장 과정에서 발생할 수 있는 시간 정밀도 차이를 허용하도록 비교 범위 설정
        LocalDateTime after = LocalDateTime.now(clock)
                .truncatedTo(ChronoUnit.SECONDS)
                .plusSeconds(1);

        Long refreshTokenId = savedRefreshToken.getId();

        entityManager.clear();

        RefreshToken findRefreshToken = refreshTokenRepository.findById(refreshTokenId).orElseThrow();

        // then

        // DB에 저장된 생성 시각이 존재하는지 검증
        assertThat(findRefreshToken.getCreatedAt()).isNotNull();

        // 실제 DB에 저장된 생성 시각이 저장 직전과 직후를 기준으로 설정한
        // UTC 시간 범위에 포함되는지 검증
        assertThat(findRefreshToken.getCreatedAt()).isBetween(before, after);
    }

    // User와 RefreshToken의 1:N 연관 관계 검증
    // 동일한 사용자가 서로 다른 Refresh Token을 저장할 수 있는지 확인
    @Test
    @DisplayName("한 명의 사용자는 여러 개의 Refresh Token을 가질 수 있어야 한다.")
    void saveMultipleRefreshTokensForSameUser() {

        // given

        // 동일한 사용자에게 서로 다른 해시값을 가진 토큰 생성
        RefreshToken firstToken = createRefreshToken("a".repeat(64));
        RefreshToken secondToken = createRefreshToken("b".repeat(64));

        // when
        RefreshToken firstSavedToken = refreshTokenRepository.saveAndFlush(firstToken);

        RefreshToken secondSavedToken = refreshTokenRepository.saveAndFlush(secondToken);

        entityManager.clear();

        RefreshToken firstFindToken = refreshTokenRepository.findById(firstSavedToken.getId()).orElseThrow();

        RefreshToken secondFindToken = refreshTokenRepository.findById(secondSavedToken.getId()).orElseThrow();

        // then

        // 서로 다른 RefreshToken 데이터로 저장되었는지 검증
        assertThat(firstFindToken.getId())
                .isNotEqualTo(secondFindToken.getId());

        // 두 RefreshToken이 동일한 사용자를 참조하는지 검증
        assertThat(firstFindToken.getUser().getId()).isEqualTo(user.getId());
        assertThat(secondFindToken.getUser().getId()).isEqualTo(user.getId());

        // 각 RefreshToken의 해시값이 정상적으로 저장되었는지 검증
        assertThat(firstFindToken.getTokenHash()).isEqualTo("a".repeat(64));
        assertThat(secondFindToken.getTokenHash()).isEqualTo("b".repeat(64));
    }

    // RefreshToken의 해시값 기반 조회 기능 검증
    // 저장된 해시값으로 올바른 RefreshToken을 조회하는지 확인
    @Test
    @DisplayName("토큰 해시값을 기준으로 Refresh Token을 조회할 수 있어야 한다.")
    void findByTokenHash() {

        // given
        String tokenHash = "a".repeat(64);

        RefreshToken refreshToken = createRefreshToken(tokenHash);

        RefreshToken savedRefreshToken = refreshTokenRepository.saveAndFlush(refreshToken);

        entityManager.clear();

        // when

        // 직접 선언한 쿼리 메서드를 이용하여 해시값 기반 조회
        RefreshToken findRefreshToken = refreshTokenRepository.findByTokenHash(tokenHash).orElseThrow();

        // then
        assertThat(findRefreshToken.getId()).isEqualTo(savedRefreshToken.getId());
        assertThat(findRefreshToken.getTokenHash()).isEqualTo(tokenHash);
        assertThat(findRefreshToken.getUser().getId()).isEqualTo(user.getId());
    }

    // 존재하지 않는 해시값에 대한 조회 결과 검증
    // 조회 대상이 존재하지 않을 경우 빈 Optional이 반환되는지 확인
    @Test
    @DisplayName("존재하지 않는 토큰 해시값으로 조회하면 빈 Optional이 반환되어야 한다.")
    void findByNonExistingTokenHash() {

        // given

        // 조회 대상과 다른 해시값을 가진 RefreshToken 저장
        RefreshToken refreshToken = createRefreshToken("a".repeat(64));

        refreshTokenRepository.saveAndFlush(refreshToken);

        entityManager.clear();

        String nonExistingTokenHash = "b".repeat(64);

        // when
        Optional<RefreshToken> findRefreshToken = refreshTokenRepository.findByTokenHash(nonExistingTokenHash);

        // then

        // 조회 조건과 일치하는 데이터가 존재하지 않는지 검증
        assertThat(findRefreshToken).isEmpty();
    }

    // tokenHash의 UNIQUE 제약조건 검증
    // 동일한 해시값을 가진 RefreshToken의 중복 저장이 차단되는지 확인
    @Test
    @DisplayName("동일한 토큰 해시값을 저장하면 데이터 무결성 위반 예외가 발생해야 한다.")
    void duplicateTokenHash() {

        // given

        // 동일한 해시값을 가진 두 RefreshToken 생성
        String tokenHash = "a".repeat(64);

        RefreshToken firstToken = createRefreshToken(tokenHash);
        RefreshToken secondToken = createRefreshToken(tokenHash);

        refreshTokenRepository.saveAndFlush(firstToken);

        // when

        // 중복된 해시값 저장 시 데이터 무결성 위반 예외 발생 검증
        DataIntegrityViolationException exception = assertThrows(
                DataIntegrityViolationException.class,
                () -> refreshTokenRepository.saveAndFlush(secondToken));

        // then

        // 실제로 위반한 DB 제약조건 이름 추출
        String constraintName = ConstraintViolationUtils.extractConstraintName(exception);

        // token_hash의 UNIQUE 제약조건 위반 여부 검증
        assertThat(constraintName)
                .isEqualToIgnoringCase("UK_REFRESH_TOKENS_TOKEN_HASH");
    }

    // RefreshToken 삭제 및 연관된 User 데이터 유지 검증
    // 토큰 삭제 시 소유 사용자까지 함께 삭제되지 않는지 확인
    @Test
    @DisplayName("Refresh Token을 삭제하더라도 소유 사용자 정보는 유지되어야 한다.")
    void deleteRefreshToken() {

        // given
        String tokenHash = "a".repeat(64);

        RefreshToken refreshToken = createRefreshToken(tokenHash);

        RefreshToken savedRefreshToken = refreshTokenRepository.saveAndFlush(refreshToken);

        Long refreshTokenId = savedRefreshToken.getId();
        Long userId = user.getId();

        // when

        // RefreshToken 삭제 및 DELETE SQL 반영
        refreshTokenRepository.delete(savedRefreshToken);
        refreshTokenRepository.flush();

        entityManager.clear();

        // then

        // 삭제된 RefreshToken이 조회되지 않는지 검증
        assertThat(refreshTokenRepository.findById(refreshTokenId)).isEmpty();
        assertThat(refreshTokenRepository.findByTokenHash(tokenHash)).isEmpty();

        // RefreshToken을 소유했던 User는 삭제되지 않았는지 검증
        assertThat(userRepository.findById(userId)).isPresent();
    }

    // Repository 테스트에 필요한 RefreshToken 객체 생성
    // 공통 사용자 및 고정된 만료 시각을 사용
    private RefreshToken createRefreshToken(String tokenHash) {

        LocalDateTime now = LocalDateTime.of(2026, 12, 14, 12, 0);

        LocalDateTime expiresAt = now.plusDays(14);
        LocalDateTime sessionExpiresAt = now.plusDays(30);

        return RefreshToken.create(user, tokenHash, expiresAt, sessionExpiresAt);
    }

}