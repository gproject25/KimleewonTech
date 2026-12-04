package com.kimleewontech.admin.dto.response;

import java.time.LocalDate;
import java.util.List;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

// 관리자 매출 대시보드 응답 (기간 합계 + 일별 매출)
@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class AdminDashboardResponse {

	private final LocalDate from;
	private final LocalDate to;
	// 기간 매출 (결제 금액 − 환불 금액)
	private final long salesAmount;
	private final long paidAmount;
	private final long refundAmount;
	// 결제된 주문 수
	private final long orderCount;
	private final long refundCount;
	// 하루 단위 매출 (조회 기간의 모든 날짜, 주문 없는 날은 0)
	private final List<AdminDailySalesResponse> daily;

	public static AdminDashboardResponse of(LocalDate from, LocalDate to, long paidAmount, long refundAmount,
		long orderCount, long refundCount, List<AdminDailySalesResponse> daily) {
		return new AdminDashboardResponse(from, to, paidAmount - refundAmount, paidAmount, refundAmount,
			orderCount, refundCount, daily);
	}
}