package com.kimleewontech.user.facade;

import static org.assertj.core.api.AssertionsForClassTypes.*;
import static org.mockito.BDDMockito.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import com.kimleewontech.admin.service.AdminService;
import com.kimleewontech.cart.service.CartService;
import com.kimleewontech.common.exception.BusinessException;
import com.kimleewontech.common.exception.ErrorCode;
import com.kimleewontech.common.security.password.EncodedPassword;
import com.kimleewontech.common.security.password.PasswordHasher;
import com.kimleewontech.common.security.password.RawPassword;
import com.kimleewontech.order.service.OrderService;
import com.kimleewontech.user.dto.request.UserRemoveRequest;
import com.kimleewontech.user.entity.User;
import com.kimleewontech.user.service.UserService;

@ExtendWith(MockitoExtension.class)
class UserRemoveFacadeTest {

	private static final Long USER_ID = 5L;

	@Mock
	private UserService userService;

	@Mock
	private PasswordHasher passwordHasher;

	@Mock
	private AdminService adminService;

	@Mock
	private OrderService orderService;

	@Mock
	private CartService cartService;

	@InjectMocks
	private UserRemoveFacade userRemoveFacade;

	private EncodedPassword encodedPassword;
	private UserRemoveRequest request;

	@BeforeEach
	void setup() {
		encodedPassword = mock(EncodedPassword.class);
		User user = mock(User.class);
		given(user.getPassword()).willReturn(encodedPassword);

		request = mock(UserRemoveRequest.class);
		given(request.getPassword()).willReturn("qwer1234!");

		given(userService.findUser(USER_ID)).willReturn(user);
	}

	@Test
	void 탈퇴_성공시_장바구니를_비우고_회원을_삭제() {
		// given
		given(passwordHasher.matches(any(RawPassword.class), eq(encodedPassword))).willReturn(true);
		given(adminService.isAdmin(USER_ID)).willReturn(false);
		given(orderService.hasOrderInProgress(USER_ID)).willReturn(false);

		// when
		userRemoveFacade.removeMyAccount(USER_ID, request);

		// then
		InOrder inOrder = inOrder(cartService, userService);
		inOrder.verify(cartService).clearCartByUser(USER_ID);
		inOrder.verify(userService).removeUser(USER_ID);

	}

	@Test
	void 탈퇴_비밀번호가_틀리면_BAD_REQUEST_INVALID_PASSWORD_예외_삭제_안함() {
		// given
		given(passwordHasher.matches(any(RawPassword.class), eq(encodedPassword))).willReturn(false);

		// when & then
		assertThatThrownBy(() -> userRemoveFacade.removeMyAccount(USER_ID, request))
			.isInstanceOfSatisfying(BusinessException.class, e -> {
				assertThat(e.getErrorCode()).isEqualTo(ErrorCode.INVALID_PASSWORD);
				assertThat(e.getErrorCode().getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
			});

		then(cartService).should(never()).clearCartByUser(any());
		then(userService).should(never()).removeUser(any());
	}

	@Test
	void 탈퇴_관리자면_CANNOT_DELETE_ADMIN_USER_예외_삭제_안함() {
		// given
		given(passwordHasher.matches(any(RawPassword.class), eq(encodedPassword))).willReturn(true);
		given(adminService.isAdmin(USER_ID)).willReturn(true);

		// when & then
		assertThatThrownBy(() -> userRemoveFacade.removeMyAccount(USER_ID, request))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode")
			.isEqualTo(ErrorCode.CANNOT_DELETE_ADMIN_USER);

		then(cartService).should(never()).clearCartByUser(any());
		then(userService).should(never()).removeUser(any());
	}

	@Test
	void 탈퇴_진행중_주문이_있으면_ORDER_IN_PROGRESS_예외_장바구니_안비움() {
		// given
		given(passwordHasher.matches(any(RawPassword.class), eq(encodedPassword))).willReturn(true);
		given(adminService.isAdmin(USER_ID)).willReturn(false);
		given(orderService.hasOrderInProgress(USER_ID)).willReturn(true);

		// when & then
		assertThatThrownBy(() -> userRemoveFacade.removeMyAccount(USER_ID, request))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode")
			.isEqualTo(ErrorCode.ORDER_IN_PROGRESS);

		then(cartService).should(never()).clearCartByUser(any());
		then(userService).should(never()).removeUser(any());
	}
}