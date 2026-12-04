package com.kimleewontech.order.dto.response;

import com.kimleewontech.order.entity.Order;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class OrderUpdateResponse {

	private Long orderId;

	private String shippingAddress;

	public static OrderUpdateResponse from(Order order) {
		return new OrderUpdateResponse(order.getId(), order.getShippingAddress());
	}
}
