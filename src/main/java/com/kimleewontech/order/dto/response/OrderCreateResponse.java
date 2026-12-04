package com.kimleewontech.order.dto.response;

import com.kimleewontech.order.entity.Order;
import com.kimleewontech.order.enums.OrderStatus;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class OrderCreateResponse {

	private Long orderId;

	private String orderNumber;

	private Long totalAmount;

	private OrderStatus status;

	private String portonePaymentId;

	public static OrderCreateResponse from(Order order, String portonePaymentId) {
		return new OrderCreateResponse(
			order.getId(),
			order.getOrderNumber(),
			order.getTotalAmount(),
			OrderStatus.PENDING_PAYMENT,
			portonePaymentId
		);
	}
}
