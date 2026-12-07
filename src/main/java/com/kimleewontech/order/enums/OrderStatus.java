package com.kimleewontech.order.enums;

public enum OrderStatus {
	PENDING_PAYMENT, // 결제대기
	ORDERED,         // 주문 완료
	PREPARING,       // 상품준비중
	READY_TO_SHIP,   // 배송준비중
	SHIPPING,        // 배송중
	DELIVERED,       // 배송완료
	REFUND_REQUESTED,// 환불처리중 (PG사 환불 진행 중, 관리자 상태 변경 불가)
	REFUNDED,        // 환불완료
	EXPIRED,         // 결제기한 만료 (결제대기 자동 취소)
	CANCELLED;       // 주문취소

	// 관리자 상태 변경은 한 단계씩만 가능, 다음 단계가 없으면 null
	public OrderStatus findNextStatus() {
		return switch (this) {
			case ORDERED -> PREPARING;
			case PREPARING -> READY_TO_SHIP;
			case READY_TO_SHIP -> SHIPPING;
			case SHIPPING -> DELIVERED;
			default -> null;
		};
	}
}
