package com.kimleewontech.user.facade;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.kimleewontech.admin.service.AdminService;
import com.kimleewontech.cart.service.CartService;
import com.kimleewontech.common.exception.BusinessException;
import com.kimleewontech.common.exception.ErrorCode;
import com.kimleewontech.common.security.password.PasswordHasher;
import com.kimleewontech.common.security.password.RawPassword;
import com.kimleewontech.order.service.OrderService;
import com.kimleewontech.user.dto.request.UserRemoveRequest;
import com.kimleewontech.user.entity.User;
import com.kimleewontech.user.service.UserService;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class UserRemoveFacade {
	// 속성
	private final UserService userService;
	private final PasswordHasher passwordHasher;
	private final AdminService adminService;
	private final OrderService orderService;
	private final CartService cartService;

	// 기능
	// 1. 회원 탈퇴 (본인)
	@Transactional
	public void removeMyAccount(Long userId, UserRemoveRequest request) {

		// 1. 회원 조회 (없거나 탈퇴 → USER_NOT_FOUND)
		User user = userService.findUser(userId);

		// 2. 비밀번호 확인 (불일치 → INVALID_PASSWORD)
		if (!passwordHasher.matches(RawPassword.of(request.getPassword()), user.getPassword())) {
			throw new BusinessException(ErrorCode.INVALID_PASSWORD);
		}

		// 3. 관리자 여부 확인 (관리자 → ADMIN_USER)
		if (adminService.isAdmin(userId)) {
			throw new BusinessException(ErrorCode.CANNOT_DELETE_ADMIN_USER);
		}

		// 4. 진행 중인 주문 확인 (있음 → ORDER_IN_PROGRESS)
		if (orderService.hasOrderInProgress(userId)) {
			throw new BusinessException(ErrorCode.ORDER_IN_PROGRESS);
		}

		// 5. 장바구니 비우기
		cartService.clearCartByUser(userId);

		// 6. 소프트 삭제
		userService.removeUser(userId);
	}
}