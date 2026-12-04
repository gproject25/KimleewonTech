package com.kimleewontech.admin.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.BDDMockito.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.kimleewontech.admin.dto.request.AdminCreateRequest;
import com.kimleewontech.admin.dto.response.AdminCreateResponse;
import com.kimleewontech.admin.entity.Admin;
import com.kimleewontech.admin.enums.AdminLevel;
import com.kimleewontech.admin.repository.AdminRepository;
import com.kimleewontech.common.exception.BusinessException;
import com.kimleewontech.common.exception.ErrorCode;
import com.kimleewontech.user.entity.User;
import com.kimleewontech.user.service.UserService;

@ExtendWith(MockitoExtension.class)
class AdminServiceTest {

	private static final Long USER_ID = 3L;
	private static final Long LOGIN_USER_ID = 1L;

	@Mock
	private AdminRepository adminRepository;

	@Mock
	private UserService userService;

	@InjectMocks
	private AdminService adminService;

	// 요청 dto에 setter가 없어서 테스트에서만 필드에 직접 값을 넣습니다.
	private AdminCreateRequest createRequest(AdminLevel adminLevel) {
		AdminCreateRequest request = new AdminCreateRequest();
		ReflectionTestUtils.setField(request, "userId", USER_ID);
		ReflectionTestUtils.setField(request, "adminLevel", adminLevel);
		return request;
	}

	private User mockUser() {
		User user = mock(User.class);
		given(user.getId()).willReturn(USER_ID);
		return user;
	}

	// 로그인한 사람이 DB에서 지금 이 등급의 관리자라고 가정합니다.
	private void givenLoginAdmin(AdminLevel adminLevel) {
		Admin loginAdmin = Admin.create(mock(User.class), adminLevel);
		given(adminRepository.findByUserIdAndDeletedAtIsNull(LOGIN_USER_ID)).willReturn(Optional.of(loginAdmin));
	}

	// === isAdmin / findAdminLevel / findAdmin (다른 도메인용) ===

	@Test
	void 관리자로_등록된_회원이면_true() {
		given(adminRepository.existsByUserIdAndDeletedAtIsNull(1L)).willReturn(true);

		assertThat(adminService.isAdmin(1L)).isTrue();
	}

	@Test
	void 관리자가_아닌_회원이면_false() {
		given(adminRepository.existsByUserIdAndDeletedAtIsNull(2L)).willReturn(false);

		assertThat(adminService.isAdmin(2L)).isFalse();
	}

	@Test
	void 관리자가_등급을_반환() {
		Admin admin = mock(Admin.class);
		given(admin.getAdminLevel()).willReturn(AdminLevel.SUPER);
		given(adminRepository.findByUserIdAndDeletedAtIsNull(1L)).willReturn(Optional.of(admin));

		assertThat(adminService.findAdminLevel(1L)).contains(AdminLevel.SUPER);
	}

	@Test
	void 관리자가_아니면_빈_값() {
		given(adminRepository.findByUserIdAndDeletedAtIsNull(2L)).willReturn(Optional.empty());

		assertThat(adminService.findAdminLevel(2L)).isEmpty();
	}

	@Test
	void 관리자면_관리자_엔티티를_반환() {
		Admin admin = mock(Admin.class);
		given(adminRepository.findByUserIdAndDeletedAtIsNull(1L)).willReturn(Optional.of(admin));

		assertThat(adminService.findAdmin(1L)).isSameAs(admin);
	}

	@Test
	void 관리자가_아니면_ADMIN_NOT_FOUND() {
		given(adminRepository.findByUserIdAndDeletedAtIsNull(2L)).willReturn(Optional.empty());

		assertThatThrownBy(() -> adminService.findAdmin(2L))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode")
			.isEqualTo(ErrorCode.ADMIN_NOT_FOUND);
	}

	// === createAdmin (임명) ===

	@Test
	void 처음_임명할땐_새_관리자를_저장() {
		// given
		givenLoginAdmin(AdminLevel.SUPER);
		User user = mockUser();
		given(userService.findUser(USER_ID)).willReturn(user);
		given(adminRepository.findByUserId(USER_ID)).willReturn(Optional.empty());
		given(adminRepository.save(any(Admin.class))).willAnswer(invocation -> invocation.getArgument(0));

		// when
		AdminCreateResponse response = adminService.createAdmin(LOGIN_USER_ID, createRequest(AdminLevel.MANAGER));

		// then
		assertThat(response.getUserId()).isEqualTo(USER_ID);
		assertThat(response.getAdminLevel()).isEqualTo(AdminLevel.MANAGER);
		assertThat(response.getAppointedAt()).isNotNull();
		then(adminRepository).should().save(any(Admin.class));
	}

	@Test
	void 해제된_회원을_재임명하면_기존_행을_복구하고_등급과_임명시각을_변경() {
		// given
		givenLoginAdmin(AdminLevel.SUPER);
		User user = mockUser();
		Admin revokedAdmin = Admin.create(user, AdminLevel.MANAGER);
		revokedAdmin.softDelete(LOGIN_USER_ID);

		// 예전에 임명됐던 상황을 만들려고 임명 시각을 과거로 넣습니다.
		LocalDateTime firstAppointedAt = LocalDateTime.of(2026, 1, 1, 0, 0);
		ReflectionTestUtils.setField(revokedAdmin, "appointedAt", firstAppointedAt);

		given(userService.findUser(USER_ID)).willReturn(user);
		given(adminRepository.findByUserId(USER_ID)).willReturn(Optional.of(revokedAdmin));

		// when
		AdminCreateResponse response = adminService.createAdmin(LOGIN_USER_ID, createRequest(AdminLevel.SUPER));

		// then
		assertThat(revokedAdmin.isDeleted()).isFalse();
		assertThat(response.getAdminLevel()).isEqualTo(AdminLevel.SUPER);
		assertThat(response.getAppointedAt()).isAfter(firstAppointedAt);
		then(adminRepository).should(never()).save(any(Admin.class));
	}

	@Test
	void 이미_관리자인_회원을_임명하면_ALREADY_ADMIN() {
		// given
		givenLoginAdmin(AdminLevel.SUPER);
		User user = mockUser();
		Admin activeAdmin = Admin.create(user, AdminLevel.MANAGER);

		given(userService.findUser(USER_ID)).willReturn(user);
		given(adminRepository.findByUserId(USER_ID)).willReturn(Optional.of(activeAdmin));

		// when & then
		assertThatThrownBy(() -> adminService.createAdmin(LOGIN_USER_ID, createRequest(AdminLevel.SUPER)))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode")
			.isEqualTo(ErrorCode.ALREADY_ADMIN);
	}

	@Test
	void 없는_회원을_임명하면_USER_NOT_FOUND() {
		// given
		givenLoginAdmin(AdminLevel.SUPER);
		given(userService.findUser(USER_ID)).willThrow(new BusinessException(ErrorCode.USER_NOT_FOUND));

		// when & then
		assertThatThrownBy(() -> adminService.createAdmin(LOGIN_USER_ID, createRequest(AdminLevel.MANAGER)))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode")
			.isEqualTo(ErrorCode.USER_NOT_FOUND);
		then(adminRepository).should(never()).save(any(Admin.class));
	}

	@Test
	void 해제된_SUPER가_임명하면_ACCESS_DENIED() {
		// given: 토큰은 남아 있지만 DB에서는 이미 해제된 상태
		given(adminRepository.findByUserIdAndDeletedAtIsNull(LOGIN_USER_ID)).willReturn(Optional.empty());

		// when & then
		assertThatThrownBy(() -> adminService.createAdmin(LOGIN_USER_ID, createRequest(AdminLevel.MANAGER)))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode")
			.isEqualTo(ErrorCode.ACCESS_DENIED);
		then(userService).shouldHaveNoInteractions();
	}

	@Test
	void MANAGER가_임명하면_ACCESS_DENIED() {
		// given
		givenLoginAdmin(AdminLevel.MANAGER);

		// when & then
		assertThatThrownBy(() -> adminService.createAdmin(LOGIN_USER_ID, createRequest(AdminLevel.MANAGER)))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode")
			.isEqualTo(ErrorCode.ACCESS_DENIED);
		then(userService).shouldHaveNoInteractions();
	}

	// === removeAdmin (해제) ===

	@Test
	void 관리자를_해제하면_해제시각과_해제한_관리자가_기록됨() {
		// given
		givenLoginAdmin(AdminLevel.SUPER);
		Admin activeAdmin = Admin.create(mock(User.class), AdminLevel.MANAGER);
		given(adminRepository.findByUserIdAndDeletedAtIsNull(USER_ID)).willReturn(Optional.of(activeAdmin));

		// when
		adminService.removeAdmin(LOGIN_USER_ID, USER_ID);

		// then
		assertThat(activeAdmin.isDeleted()).isTrue();
		assertThat(activeAdmin.getDeletedBy()).isEqualTo(LOGIN_USER_ID);
	}

	@Test
	void 자기_자신을_해제하면_CANNOT_REVOKE_SELF() {
		// when & then
		assertThatThrownBy(() -> adminService.removeAdmin(LOGIN_USER_ID, LOGIN_USER_ID))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode")
			.isEqualTo(ErrorCode.CANNOT_REVOKE_SELF);
		then(adminRepository).shouldHaveNoInteractions();
	}

	@Test
	void 관리자가_아닌_회원을_해제하면_ADMIN_NOT_FOUND() {
		// given
		givenLoginAdmin(AdminLevel.SUPER);
		given(adminRepository.findByUserIdAndDeletedAtIsNull(USER_ID)).willReturn(Optional.empty());

		// when & then
		assertThatThrownBy(() -> adminService.removeAdmin(LOGIN_USER_ID, USER_ID))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode")
			.isEqualTo(ErrorCode.ADMIN_NOT_FOUND);
	}

	@Test
	void MANAGER가_해제하면_ACCESS_DENIED() {
		// given
		givenLoginAdmin(AdminLevel.MANAGER);

		// when & then
		assertThatThrownBy(() -> adminService.removeAdmin(LOGIN_USER_ID, USER_ID))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode")
			.isEqualTo(ErrorCode.ACCESS_DENIED);
		then(adminRepository).should(never()).findByUserIdAndDeletedAtIsNull(USER_ID);
	}
	// ==== 관리자 등급 여러 명 조회 ====

	@Test
	void 관리자등급조회_빈_목록이면_조회하지_않고_빈_Map() {
		// when
		Map<Long, AdminLevel> result = adminService.findAdminLevels(List.of());

		// then
		assertThat(result).isEmpty();
		then(adminRepository).should(never()).findAllByUserIdInAndDeletedAtIsNull(any());
	}

	@Test
	void 관리자등급조회_관리자인_회원만_Map에_담김() {
		// given (1번은 MANAGER, 2번은 일반 회원)
		User user = mock(User.class);
		given(user.getId()).willReturn(1L);
		Admin admin = mock(Admin.class);
		given(admin.getUser()).willReturn(user);
		given(admin.getAdminLevel()).willReturn(AdminLevel.MANAGER);
		given(adminRepository.findAllByUserIdInAndDeletedAtIsNull(List.of(1L, 2L))).willReturn(List.of(admin));

		// when
		Map<Long, AdminLevel> result = adminService.findAdminLevels(List.of(1L, 2L));

		// then
		assertThat(result).hasSize(1);
		assertThat(result.get(1L)).isEqualTo(AdminLevel.MANAGER);
		assertThat(result.get(2L)).isNull();
	}
}