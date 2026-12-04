package com.kimleewontech.order.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum OrderPeriod {
	ONE_MONTH(1),     // 1개월
	THREE_MONTHS(3),  // 3개월 (기본)
	SIX_MONTHS(6),    // 6개월
	ONE_YEAR(12),     // 1년
	TWO_YEARS(24),    // 2년
	THREE_YEARS(36),  // 3년
	FOUR_YEARS(48),   // 4년
	FIVE_YEARS(60);   // 5년 (최대)

	private final int months;
}
