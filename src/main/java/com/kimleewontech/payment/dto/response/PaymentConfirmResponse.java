package com.kimleewontech.payment.dto.response;

import java.time.LocalDateTime;

import com.kimleewontech.order.enums.OrderStatus;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class PaymentConfirmResponse {

	private final Long orderId;
	private final String orderNumber;
	private final OrderStatus status;
	private final Long amount;
	private final String method;
	private final LocalDateTime approvedAt;

	public static PaymentConfirmResponse of(Long orderId, String orderNumber, Long amount,
		String method, LocalDateTime approvedAt) {
		return new PaymentConfirmResponse(orderId, orderNumber, OrderStatus.ORDERED, amount, method, approvedAt);
	}
}