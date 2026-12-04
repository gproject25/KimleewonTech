package com.kimleewontech.admin.dto.response;

import java.time.LocalDateTime;

import com.kimleewontech.order.dto.info.OrderAdminInfo;
import com.kimleewontech.order.enums.OrderStatus;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

// 관리자 주문 목록의 각 주문 정보
@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class AdminOrderFindResponse {

	private final Long orderId;
	private final String orderNumber;
	// 주문한 회원의 이메일
	private final String userEmail;
	private final Long totalAmount;
	private final OrderStatus status;
	// 바꿀 수 있는 다음 상태 (바꿀 수 없으면 null)
	private final OrderStatus nextStatus;
	private final LocalDateTime createdAt;

	public static AdminOrderFindResponse from(OrderAdminInfo info) {
		return new AdminOrderFindResponse(info.getOrderId(), info.getOrderNumber(), info.getUserEmail(),
			info.getTotalAmount(), info.getStatus(), info.getNextStatus(), info.getCreatedAt()
		);
	}
}
