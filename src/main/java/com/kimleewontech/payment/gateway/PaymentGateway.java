package com.kimleewontech.payment.gateway;

import com.kimleewontech.payment.dto.info.PaymentGatewayInfo;

public interface PaymentGateway {

	// PortOne 결제 단건조회 (GET /payments/{paymentId})
	PaymentGatewayInfo getPayment(String portonePaymentId);

	// PortOne 결제 취소 (POST /payments/{paymentId}/cancel), 실패하면 PAYMENT_CANCEL_FAILED
	void cancelPayment(String portonePaymentId, String reason);
}
