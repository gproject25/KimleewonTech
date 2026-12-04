package com.kimleewontech.admin.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.BDDMockito.*;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.util.ReflectionTestUtils;

import com.kimleewontech.admin.dto.response.AdminUserFindResponse;
import com.kimleewontech.admin.enums.AdminLevel;
import com.kimleewontech.cart.service.CartService;
import com.kimleewontech.common.exception.BusinessException;
import com.kimleewontech.common.exception.ErrorCode;
import com.kimleewontech.common.response.PageResponse;
import com.kimleewontech.common.security.password.EncodedPassword;
import com.kimleewontech.order.dto.info.OrderSummaryInfo;
import com.kimleewontech.order.service.OrderService;
import com.kimleewontech.user.entity.User;
import com.kimleewontech.user.service.UserService;

@ExtendWith(MockitoExtension.class)
class AdminUserServiceTest {

	private static final Long USER_ID = 5L;

	@Mock
	private UserService userService;

	@Mock
	private AdminService adminService;

	@Mock
	private OrderService orderService;

	@Mock
	private CartService cartService;

	@InjectMocks
	private AdminUserService adminUserService;

	// ===== 회원 삭제 =====

	@Test
	void 회원삭제_성공시_장바구니를_비우고_회원을_삭제() {
		// given
		given(adminService.isAdmin(USER_ID)).willReturn(false);
		given(orderService.hasOrderInProgress(USER_ID)).willReturn(false);

		// when
		adminUserService.removeUser(USER_ID);

		// then (장바구니 비우기 → 회원 삭제 순서)
		InOrder inOrder = inOrder(cartService, userService);
		inOrder.verify(cartService).clearCartByUser(USER_ID);
		inOrder.verify(userService).removeUser(USER_ID);
	}

	@Test
	void 회원삭제_관리자면_CANNOT_DELETE_ADMIN_USER_예외_삭제_안함() {
		// given
		given(adminService.isAdmin(USER_ID)).willReturn(true);

		// when & then
		assertThatThrownBy(() -> adminUserService.removeUser(USER_ID))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode")
			.isEqualTo(ErrorCode.CANNOT_DELETE_ADMIN_USER);

		then(orderService).should(never()).hasOrderInProgress(any());
		then(cartService).should(never()).clearCartByUser(any());
		then(userService).should(never()).removeUser(any());
	}

	@Test
	void 회원삭제_진행중_주문이_있으면_ORDER_IN_PROGRESS_예외_삭제_안함() {
		// given
		given(adminService.isAdmin(USER_ID)).willReturn(false);
		given(orderService.hasOrderInProgress(USER_ID)).willReturn(true);

		// when & then
		assertThatThrownBy(() -> adminUserService.removeUser(USER_ID))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode")
			.isEqualTo(ErrorCode.ORDER_IN_PROGRESS);

		then(cartService).should(never()).clearCartByUser(any());
		then(userService).should(never()).removeUser(any());
	}

	@Test
	void 회원삭제_없거나_탈퇴한_회원이면_USER_NOT_FOUND_예외() {
		// given
		given(adminService.isAdmin(USER_ID)).willReturn(false);
		given(orderService.hasOrderInProgress(USER_ID)).willReturn(false);
		willThrow(new BusinessException(ErrorCode.USER_NOT_FOUND))
			.given(userService).removeUser(USER_ID);

		// when & then
		assertThatThrownBy(() -> adminUserService.removeUser(USER_ID))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode")
			.isEqualTo(ErrorCode.USER_NOT_FOUND);
	}

	// ===== 회원 목록 조회 =====

	@Test
	void 회원목록조회_관리자등급과_주문집계를_합쳐서_응답() {
		// given (1번: 관리자 + 주문 있음, 2번: 일반 회원 + 주문 없음)
		User admin = createUser(1L, "김관리", "admin@example.com");
		User customer = createUser(2L, "김손님", "customer@example.com");
		Pageable pageable = PageRequest.of(0, 20);
		given(userService.findUsers("김", pageable))
			.willReturn(new PageImpl<>(List.of(admin, customer), pageable, 2));
		given(adminService.findAdminLevels(List.of(1L, 2L)))
			.willReturn(Map.of(1L, AdminLevel.MANAGER));
		given(orderService.findOrderSummaries(List.of(1L, 2L)))
			.willReturn(Map.of(1L, OrderSummaryInfo.of(3L, 50000L)));

		// when
		PageResponse<AdminUserFindResponse> result = adminUserService.findUsers("김", pageable);

		// then
		assertThat(result.getContent()).hasSize(2);
		assertThat(result.getTotalElements()).isEqualTo(2);

		AdminUserFindResponse first = result.getContent().get(0);
		assertThat(first.getUserId()).isEqualTo(1L);
		assertThat(first.getAdminLevel()).isEqualTo(AdminLevel.MANAGER);
		assertThat(first.getOrderCount()).isEqualTo(3L);
		assertThat(first.getTotalPaidAmount()).isEqualTo(50000L);

		AdminUserFindResponse second = result.getContent().get(1);
		assertThat(second.getUserId()).isEqualTo(2L);
		assertThat(second.getAdminLevel()).isNull();
		assertThat(second.getOrderCount()).isZero();
		assertThat(second.getTotalPaidAmount()).isZero();
	}

	// 테스트용 회원 (id는 DB가 넣어 주는 값이라 직접 넣음)
	private User createUser(Long id, String name, String email) {
		User user = User.create(name, email, mock(EncodedPassword.class), "01012345678");
		ReflectionTestUtils.setField(user, "id", id);
		return user;
	}
}