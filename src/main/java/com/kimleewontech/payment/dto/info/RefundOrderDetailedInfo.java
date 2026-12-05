package com.kimleewontech.payment.dto.info;

import java.time.LocalDateTime;

import com.kimleewontech.payment.entity.Refund;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

// 환불 조회 외부 API
@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class RefundOrderDetailedInfo {
	private final Long refundId;
	private final Long amount;
	private final String reason;
	private final LocalDateTime refundedAt;

	public static RefundOrderDetailedInfo from(Refund refund) {
		return new RefundOrderDetailedInfo(refund.getId(), refund.getAmount(), refund.getReason(),
			refund.getRefundedAt());
	}
}
