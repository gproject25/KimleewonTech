package com.kimleewontech.admin.dto.response;

import java.time.LocalDate;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

// 매출 대시보드의 하루 매출
@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class AdminDailySalesResponse {

	private final LocalDate date;
	// 당일 매출 (결제금액 - 환불금액)
	private final long salesAmount;
	// 당일 결제된 주문 수
	private final long orderCount;

	public static AdminDailySalesResponse of(LocalDate date, long paidAmount, long refundAmount, long orderCount) {
		return new AdminDailySalesResponse(date, paidAmount - refundAmount, orderCount);
	}
}
