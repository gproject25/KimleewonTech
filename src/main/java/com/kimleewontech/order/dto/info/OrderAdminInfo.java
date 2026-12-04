package com.kimleewontech.order.dto.info;

import java.time.LocalDateTime;

import com.kimleewontech.order.entity.Order;
import com.kimleewontech.order.enums.OrderStatus;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

// 관리자 주문 목록의 주문 정보
@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class OrderAdminInfo {

	private final Long orderId;
	private final String orderNumber;
	private final String userEmail;
	private final Long totalAmount;
	private final OrderStatus status;
	// 관리자가 바꿀 수 있는 다음상태
	private final OrderStatus nextStatus;
	private final LocalDateTime createdAt;

	public static OrderAdminInfo from(Order order) {
		return new OrderAdminInfo(order.getId(), order.getOrderNumber(), order.getUser().getEmail(),
			order.getTotalAmount(), order.getStatus(), findNextStatus(order.getStatus()), order.getCreatedAt());
	}

	// 관리자 상태 변경은 한 단계씩 가능
	private static OrderStatus findNextStatus(OrderStatus status) {
		return switch (status) {
			case ORDERED -> OrderStatus.PREPARING;
			case PREPARING -> OrderStatus.READY_TO_SHIP;
			case READY_TO_SHIP -> OrderStatus.SHIPPING;
			case SHIPPING -> OrderStatus.DELIVERED;
			default -> null;
		};
	}
}
