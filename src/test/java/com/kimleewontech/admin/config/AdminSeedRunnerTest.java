package com.kimleewontech.admin.config;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.*;

import java.util.function.Consumer;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;

import com.kimleewontech.admin.entity.Admin;
import com.kimleewontech.admin.enums.AdminLevel;
import com.kimleewontech.admin.repository.AdminRepository;
import com.kimleewontech.common.exception.BusinessException;
import com.kimleewontech.common.exception.ErrorCode;
import com.kimleewontech.user.dto.request.UserCreateRequest;
import com.kimleewontech.user.dto.response.UserCreateResponse;
import com.kimleewontech.user.entity.User;
import com.kimleewontech.user.service.AuthService;
import com.kimleewontech.user.service.UserService;

@ExtendWith(MockitoExtension.class)
class AdminSeedRunnerTest {

	@Mock
	private AdminRepository adminRepository;

	@Mock
	private AuthService authService;

	@Mock
	private UserService userService;

	@Mock
	private TransactionTemplate transactionTemplate;

	// 테스트용 가짜 값 (실제 계정 정보 아님)
	private final AdminSeedProperties configured =
		new AdminSeedProperties("테스트관리자", "seed@test.com", "Test1234!", "01000000000");

	private final AdminSeedProperties notConfigured =
		new AdminSeedProperties(null, null, null, null);

	private AdminSeedRunner runner(AdminSeedProperties properties) {
		return new AdminSeedRunner(properties, adminRepository, authService, userService, transactionTemplate);
	}

	// mock TransactionTemplate이 넘겨받은 람다를 그대로 실행하게 한다
	private void runInsideTransaction() {
		willAnswer(invocation -> {
			Consumer<TransactionStatus> action = invocation.getArgument(0);
			action.accept(mock(TransactionStatus.class));
			return null;
		}).given(transactionTemplate).executeWithoutResult(any());
	}

	@Test
	@DisplayName("SUPER가 없으면 회원가입으로 회원을 만들고 SUPER로 임명")
	void createSuperAdmin() {
		// given
		runInsideTransaction();
		given(adminRepository.existsByAdminLevelAndDeletedAtIsNull(AdminLevel.SUPER)).willReturn(false);
		UserCreateResponse response = mock(UserCreateResponse.class);
		given(response.getUserId()).willReturn(1L);
		given(authService.createUser(any(UserCreateRequest.class))).willReturn(response);
		given(userService.findUser(1L)).willReturn(mock(User.class));

		// when
		runner(configured).run(null);

		// then: 설정값 그대로 회원가입 요청
		ArgumentCaptor<UserCreateRequest> request = ArgumentCaptor.forClass(UserCreateRequest.class);
		then(authService).should().createUser(request.capture());
		assertThat(request.getValue().getEmail()).isEqualTo("seed@test.com");

		// then: SUPER로 저장
		ArgumentCaptor<Admin> admin = ArgumentCaptor.forClass(Admin.class);
		then(adminRepository).should().save(admin.capture());
		assertThat(admin.getValue().isSuper()).isTrue();
	}

	@Test
	@DisplayName("SUPER가 이미 있으면 아무것도 만들지 않음")
	void skip_whenSuperExists() {
		// given
		given(adminRepository.existsByAdminLevelAndDeletedAtIsNull(AdminLevel.SUPER)).willReturn(true);

		// when
		runner(configured).run(null);

		// then
		then(authService).shouldHaveNoInteractions();
		then(adminRepository).should(never()).save(any());
	}

	@Test
	@DisplayName("설정값이 없으면 SUPER 존재 확인도 하지 않고 건너뜀")
	void skip_whenNotConfigured() {
		// when
		runner(notConfigured).run(null);

		// then
		then(adminRepository).shouldHaveNoInteractions();
		then(authService).shouldHaveNoInteractions();
	}

	@Test
	@DisplayName("같은 이메일 회원이 있으면 예외 없이 건너뜀 (앱 시작 실패 안 함)")
	void skip_whenDuplicateEmail() {
		// given
		runInsideTransaction();
		given(adminRepository.existsByAdminLevelAndDeletedAtIsNull(AdminLevel.SUPER)).willReturn(false);
		given(authService.createUser(any(UserCreateRequest.class)))
			.willThrow(new BusinessException(ErrorCode.DUPLICATE_EMAIL));

		// when & then
		assertThatCode(() -> runner(configured).run(null)).doesNotThrowAnyException();
		then(adminRepository).should(never()).save(any());
	}

	@Test
	@DisplayName("이메일 중복이 아닌 예외는 그대로 던짐 (문제를 숨기지 않음)")
	void rethrow_whenOtherException() {
		// given
		runInsideTransaction();
		given(adminRepository.existsByAdminLevelAndDeletedAtIsNull(AdminLevel.SUPER)).willReturn(false);
		given(authService.createUser(any(UserCreateRequest.class)))
			.willThrow(new BusinessException(ErrorCode.INVALID_INPUT));

		// when & then
		assertThatThrownBy(() -> runner(configured).run(null))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode").isEqualTo(ErrorCode.INVALID_INPUT);
	}
}