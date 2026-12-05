package com.kimleewontech.payment.dto.info;

import java.time.LocalDateTime;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class PaymentGatewayInfo {

	private static final String PAID = "PAID";
	private static final String CANCELLED = "CANCELLED";

	private final String portonePaymentId;
	private final String status;
	private final Long amount;
	private final String method;
	private final LocalDateTime paidAt;

	public static PaymentGatewayInfo of(String portonePaymentId, String status, Long amount, String method,
		LocalDateTime paidAt) {
		return new PaymentGatewayInfo(portonePaymentId, status, amount, method, paidAt);
	}

	// Portone 기준으로 결제가 끝났는지
	public boolean isPaid() {
		return PAID.equals(status);
	}

	// Portone 기준으로 결제가 전체 취소되었는지
	public boolean isCancelled() {
		return CANCELLED.equals(status);
	}

	// DB 저장된 금액과 PortOne 금액이 같은지
	public boolean isAmountMatched(Long expectedAmount) {
		return amount != null && amount.equals(expectedAmount);
	}
}
