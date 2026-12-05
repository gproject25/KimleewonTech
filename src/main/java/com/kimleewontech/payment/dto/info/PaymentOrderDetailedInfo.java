package com.kimleewontech.payment.dto.info;

import java.time.LocalDateTime;

import com.kimleewontech.payment.entity.Payment;
import com.kimleewontech.payment.enums.PaymentStatus;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

// 결제 조회 외부 API
@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class PaymentOrderDetailedInfo {
	private final Long paymentId;
	private final String portonePaymentId;
	private final PaymentStatus status;
	private final Long amount;
	private final LocalDateTime approvedAt;

	public static PaymentOrderDetailedInfo from(Payment payment) {
		return new PaymentOrderDetailedInfo(payment.getId(), payment.getPortonePaymentId(), payment.getStatus(),
			payment.getAmount(),
			payment.getApprovedAt());
	}
}
