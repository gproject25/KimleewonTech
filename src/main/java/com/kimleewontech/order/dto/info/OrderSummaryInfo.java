package com.kimleewontech.order.dto.info;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 회원 한 명의 주문 집계. (관리자 회원 목록의 orderCount · totalPaidAmount)
 *
 * <p>주문완료 ~ 배송완료 주문만 집계한다.
 */
@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class OrderSummaryInfo {

	private final long orderCount;      // 주문 수
	private final long totalPaidAmount; // 결제 금액 합계

	public static OrderSummaryInfo of(long orderCount, long totalPaidAmount) {
		return new OrderSummaryInfo(orderCount, totalPaidAmount);
	}
}
