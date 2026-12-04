package com.kimleewontech.payment.enums;

public enum PaymentStatus {
	READY,     // 주문 생성 때 저장, 결제 전
	PAID,      // 결제 확인 성공
	FAILED,    // PortOne 상태가 PAID가 아님, 금액 불일치
	CANCELLED, // 결제 전 취소, 30분 만료
	REFUNDED   // 결제 후 환불
}
