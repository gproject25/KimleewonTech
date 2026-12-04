package com.kimleewontech.order.dto.info;

import java.util.List;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

// 기간 매출 집계 (매출 대시보드용)
@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class OrderSalesInfo {

	// 기간 내 결제된 금액 합계 (paid_at 기준)
	private final long paidAmount;
	// 기간 내 환불된 금액 합계 (refunded_at 기준)
	private final long refundAmount;
	// 기간 내 결제된 주문 수
	private final long orderCount;
	// 기간 내 환불된 주문 수
	private final long refundCount;
	// 하루씩 집계 (주문이 있는 날만, 날짜 순)
	private final List<OrderDailySalesInfo> daily;

	public static OrderSalesInfo of(long paidAmount, long refundAmount, long orderCount, long refundCount,
		List<OrderDailySalesInfo> daily) {
		return new OrderSalesInfo(paidAmount, refundAmount, orderCount, refundCount, daily);
	}
}
