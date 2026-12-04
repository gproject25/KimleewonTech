package com.kimleewontech.order.dto.info;

import com.kimleewontech.order.entity.Order;
import com.kimleewontech.order.enums.OrderStatus;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class OrderStatusInfo {

	private final Long orderId;

	private final OrderStatus status;

	public static OrderStatusInfo from(Order order) {
		return new OrderStatusInfo(order.getId(), order.getStatus());
	}
}
