package com.kimleewontech.admin.service;

import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kimleewontech.admin.dto.response.AdminOrderDetailResponse;
import com.kimleewontech.admin.dto.response.AdminOrderFindResponse;
import com.kimleewontech.admin.dto.response.AdminOrderStatusResponse;
import com.kimleewontech.common.response.PageResponse;
import com.kimleewontech.order.dto.info.OrderAdminDetailedInfo;
import com.kimleewontech.order.enums.OrderStatus;
import com.kimleewontech.order.service.OrderService;
import com.kimleewontech.payment.dto.info.PaymentOrderDetailedInfo;
import com.kimleewontech.payment.dto.info.RefundOrderDetailedInfo;
import com.kimleewontech.payment.service.PaymentService;
import com.kimleewontech.user.dto.info.UserOrderDetailedInfo;
import com.kimleewontech.user.service.UserService;

import lombok.RequiredArgsConstructor;

// 관리자의 주문 관리 기능
// 관리자가 주문 서비스를 부르는 방향이라 분리했습니다.
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminOrderService {

	private final OrderService orderService;
	private final UserService userService;
	private final PaymentService paymentService;

	// 관리자 주문 목록: 주문번호/회원 이메일 검색, 상태 필터, 페이징
	public PageResponse<AdminOrderFindResponse> findOrders(String keyword, OrderStatus status, Pageable pageable) {
		return PageResponse.from(
			orderService.findAdminOrders(keyword, status, pageable), AdminOrderFindResponse::from
		);
	}

	@Transactional
	public AdminOrderStatusResponse updateOrderStatus(Long orderId) {
		return AdminOrderStatusResponse.from(orderService.updateOrderStatus(orderId));
	}

	// 관리자 주문 상세 조회
	public AdminOrderDetailResponse getOrderDetail(Long orderId) {
		OrderAdminDetailedInfo order = orderService.findAdminOrderDetail(orderId);
		UserOrderDetailedInfo user = userService.findOrderDetailedInfo(order.getUserId());
		PaymentOrderDetailedInfo payment = paymentService.findOrderDetailedInfo(orderId);
		RefundOrderDetailedInfo refund = paymentService.findRefundDetailedInfo(orderId);

		return AdminOrderDetailResponse.of(order, user, payment, refund);
	}
}
