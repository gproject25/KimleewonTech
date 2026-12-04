package com.kimleewontech.payment.entity;

import java.time.LocalDateTime;

import com.kimleewontech.common.entity.BaseEntity;
import com.kimleewontech.order.entity.Order;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

// 환불 이력: PortOne 취소 성공 후 저장
// 시퀀스 4번 -> 8번 화살표에 쓰이는 엔티티
@Getter
@Entity
@Table(name = "refunds")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Refund extends BaseEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	// 환불한 주문
	@OneToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "order_id", unique = true)
	private Order order;

	// 환불 금액
	@Column(nullable = false)
	private Long amount;

	// 환불 사유
	@Column(length = 255)
	private String reason;

	// 환불 완료 시각
	@Column(nullable = false)
	private LocalDateTime refundedAt;

	@Builder(access = AccessLevel.PRIVATE)
	private Refund(Order order, String reason, Long amount, LocalDateTime refundedAt) {
		this.order = order;
		this.reason = reason;
		this.amount = amount;
		this.refundedAt = refundedAt;
	}

	// PortOne 취소 성공 후 호출: 환불 이력 생성
	// 환불 시각: now
	public static Refund create(Order order, Long amount, String reason) {
		return Refund.builder()
			.order(order)
			.amount(amount)
			.reason(reason)
			.refundedAt(LocalDateTime.now())
			.build();
	}
}
