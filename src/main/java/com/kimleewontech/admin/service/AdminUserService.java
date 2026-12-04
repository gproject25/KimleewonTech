package com.kimleewontech.admin.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kimleewontech.admin.dto.response.AdminUserFindResponse;
import com.kimleewontech.admin.enums.AdminLevel;
import com.kimleewontech.cart.service.CartService;
import com.kimleewontech.common.exception.BusinessException;
import com.kimleewontech.common.exception.ErrorCode;
import com.kimleewontech.common.response.PageResponse;
import com.kimleewontech.order.dto.info.OrderSummaryInfo;
import com.kimleewontech.order.service.OrderService;
import com.kimleewontech.user.entity.User;
import com.kimleewontech.user.service.UserService;

import lombok.RequiredArgsConstructor;

// 관리자 회원관리기능
// AdminService가 주문, 장바구니를 직접 부르면 상품이랑 순환참조가 생겨서 따로 분리합니다.
// 이 서비스는 컨트롤러에서만 호출합니다. (다시 순환이 생기는걸 막아요)
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminUserService {

	private final UserService userService;
	private final AdminService adminService;
	private final OrderService orderService;
	private final CartService cartService;

	// 관리자 회원 목록: 회원을 조회한 뒤 관리자 등급, 주문수/결제 금액을 한번에 붙입니다.
	public PageResponse<AdminUserFindResponse> findUsers(String keyword, Pageable pageable) {
		// 1. 요청한 페이지의 회원 목록 조회 (탈퇴 회원 제외, 이름/이메일 검색)
		Page<User> userPage = userService.findUsers(keyword, pageable);

		// 2. 관리자 등급과 주문 정보를 한 번에 조회하기 위해 회원 id 목록 만들기
		List<Long> userIds = new ArrayList<>();
		for (User user : userPage.getContent()) {
			userIds.add(user.getId());
		}

		// 3. 회원 id 목록으로 관리자 등급과 주문 집계를 한 번에 조회 (회원마다 따로 조회하면 N+1 문제 발생)
		Map<Long, AdminLevel> adminLevels = adminService.findAdminLevels(userIds);
		Map<Long, OrderSummaryInfo> orderSummaries = orderService.findOrderSummaries(userIds);

		// 4. 회원마다 응답 한 줄로 변환 (주문이 없는 회원은 주문 수·결제 금액 0)
		return PageResponse.from(userPage, user -> {
			OrderSummaryInfo orderSummary = orderSummaries.get(user.getId());
			long orderCount = (orderSummary == null) ? 0 : orderSummary.getOrderCount();
			long totalPaidAmount = (orderSummary == null) ? 0 : orderSummary.getTotalPaidAmount();
			return AdminUserFindResponse.of(user, adminLevels.get(user.getId()), orderCount, totalPaidAmount);
		});
	}

	// 관리자 회원 삭제: 관리자면 먼저 관리자 해제, 진행 중인 주문이 있으면 삭제할 수 없습니다.
	@Transactional
	public void removeUser(Long userId) {
		if (adminService.isAdmin(userId)) {
			throw new BusinessException(ErrorCode.CANNOT_DELETE_ADMIN_USER);
		}
		if (orderService.hasOrderInProgress(userId)) {
			throw new BusinessException(ErrorCode.ORDER_IN_PROGRESS);
		}
		// 장바구니를 먼저 비웁니다.
		cartService.clearCartByUser(userId);
		userService.removeUser(userId);
	}

}
