package com.kimleewontech.order.dto.info;

import java.time.LocalDateTime;
import java.util.List;

import com.kimleewontech.order.entity.Order;
import com.kimleewontech.order.entity.OrderItem;
import com.kimleewontech.order.enums.OrderStatus;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class OrderAdminDetailedInfo {
	private final Long userId;
	private final Long orderId;
	private final String orderNumber;
	private final Long totalAmount;
	private final OrderStatus status;
	private final String shippingAddress;
	private final LocalDateTime createdAt;
	private final List<OrderItemDetailedInfo> items;

	public static OrderAdminDetailedInfo from(Order order, List<OrderItem> orderItems) {
		return new OrderAdminDetailedInfo(order.getUser().getId(), order.getId(), order.getOrderNumber(),
			order.getTotalAmount(),
			order.getStatus(), order.getShippingAddress(),
			order.getCreatedAt(),
			orderItems.stream().map(OrderItemDetailedInfo::from).toList());
	}
}