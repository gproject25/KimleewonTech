package com.kimleewontech.payment.dto.info;

import com.kimleewontech.payment.entity.Payment;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public class WebhookProcessInfo {

	// 속성
	private final String eventType; // 웹훅 이벤트 종류
	private final String portonePaymentId; // 포트원 결제 ID
	private final Payment payment; // DB에서 조회한 결제 정보
	private final PaymentGatewayInfo paymentGatewayInfo; // 포트원에서 조회한 결제 정보
}
