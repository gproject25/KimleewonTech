package com.kimleewontech.payment.dto.response;

import java.time.LocalDateTime;

import com.kimleewontech.order.enums.OrderStatus;
import com.kimleewontech.payment.entity.Refund;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class PaymentRefundResponse {

	private Long orderId;

	private OrderStatus status; // 주문 상태(REFUNDED)

	private Long refundAmount;

	private LocalDateTime refundedAt;

	// DB 변경이 끝난 뒤 호출
	// Refund 안의 주문에서 주문 정보 꺼내기
	public static PaymentRefundResponse from(Refund refund) {
		return new PaymentRefundResponse(
			refund.getOrder().getId(),
			refund.getOrder().getStatus(),
			refund.getAmount(),
			refund.getRefundedAt()
		);
	}
}
