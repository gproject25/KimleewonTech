package com.kimleewontech.order.dto.response;

import java.time.LocalDateTime;

import com.kimleewontech.order.entity.Order;
import com.kimleewontech.order.enums.OrderStatus;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class OrderCancelResponse {

	private Long orderId;

	private OrderStatus status;

	private LocalDateTime cancelledAt;

	public static OrderCancelResponse from(Order order) {
		return new OrderCancelResponse(order.getId(), order.getStatus(), order.getCancelledAt());
	}
}
