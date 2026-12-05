package com.kimleewontech.admin.dto.response;

import com.kimleewontech.order.dto.info.OrderAdminDetailedInfo;
import com.kimleewontech.payment.dto.info.PaymentOrderDetailedInfo;
import com.kimleewontech.payment.dto.info.RefundOrderDetailedInfo;
import com.kimleewontech.user.dto.info.UserOrderDetailedInfo;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

// 관리자 주문 상세 조회 응답
@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class AdminOrderDetailResponse {
	private final OrderAdminDetailedInfo order;        // 주문 + 주문 상품
	private final UserOrderDetailedInfo customer;      // 고객
	private final PaymentOrderDetailedInfo payment;    // 결제 (없으면 null)
	private final RefundOrderDetailedInfo refund;      // 환불 (없으면 null)

	public static AdminOrderDetailResponse of(OrderAdminDetailedInfo order, UserOrderDetailedInfo customer,
		PaymentOrderDetailedInfo payment, RefundOrderDetailedInfo refund) {
		return new AdminOrderDetailResponse(order, customer, payment, refund);
	}
}