package com.kimleewontech.order.dto.info;

import java.time.LocalDate;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

// 하루 매출 집계 (매출 대시보드용, 주문이 있는 날만)
@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class OrderDailySalesInfo {

	private final LocalDate date;
	// 그날 결제된 금액 합계
	private final long paidAmount;
	// 그날 환불된 금액 합계
	private final long refundAmount;
	// 그날 결제된 주문 수
	private final long orderCount;

	public static OrderDailySalesInfo of(LocalDate date, long paidAmount, long refundAmount, long orderCount) {
		return new OrderDailySalesInfo(date, paidAmount, refundAmount, orderCount);
	}
}