package com.kimleewontech.admin.dto.response;

import com.kimleewontech.order.dto.info.OrderStatusInfo;
import com.kimleewontech.order.enums.OrderStatus;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class AdminOrderStatusResponse {

	private final Long orderId;

	private final OrderStatus status;

	public static AdminOrderStatusResponse from(OrderStatusInfo info) {
		return new AdminOrderStatusResponse(info.getOrderId(), info.getStatus());
	}
}
