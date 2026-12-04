package com.kimleewontech.payment.entity;

import java.time.LocalDateTime;
import java.util.UUID;

import com.kimleewontech.common.entity.BaseEntity;
import com.kimleewontech.common.exception.BusinessException;
import com.kimleewontech.common.exception.ErrorCode;
import com.kimleewontech.order.entity.Order;
import com.kimleewontech.payment.enums.PaymentStatus;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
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

@Getter
@Entity
@Table(name = "payments")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Payment extends BaseEntity {

	private static final String PORTONE_PAYMENT_ID_PREFIX = "payment-";

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@OneToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "order_id", unique = true)
	private Order order;

	@Column(nullable = false, unique = true, length = 64)
	private String portonePaymentId; // PortOne에 넘기는 결제 번호 (우리 서버가 생성)

	@Column(nullable = false)
	private Long amount;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private PaymentStatus status;

	@Column(length = 30)
	private String method; // CARD 등, 결제 확인 때 PortOne 응답에서 채움

	private LocalDateTime approvedAt;  // 결제 승인 시각

	private LocalDateTime cancelledAt; // 결제 전 취소 · 환불 시각

	@Builder(access = AccessLevel.PRIVATE)
	private Payment(Order order, String portonePaymentId, Long amount, PaymentStatus status) {
		this.order = order;
		this.portonePaymentId = portonePaymentId;
		this.amount = amount;
		this.status = status;
	}

	// 주문 생성 때 호출: 결제 번호를 만들고 READY로 저장
	// KG이니시스 주문번호(oid)는 최대 40자 → "payment-"(8자) + 하이픈 뺀 UUID(32자) = 40자
	public static Payment create(Order order) {
		return Payment.builder()
			.order(order)
			.portonePaymentId(PORTONE_PAYMENT_ID_PREFIX + UUID.randomUUID().toString().replace("-", ""))
			.amount(order.getTotalAmount())
			.status(PaymentStatus.READY)
			.build();
	}

	public boolean isReady() {
		return status == PaymentStatus.READY;
	}

	public boolean isPaid() {
		return status == PaymentStatus.PAID;
	}

	// 결제 확인 성공 (READY → PAID)
	public void markPaid(String method, LocalDateTime approvedAt) {
		validateStatus(PaymentStatus.READY);
		this.status = PaymentStatus.PAID;
		this.method = method;
		this.approvedAt = approvedAt;
	}

	// 결제 안 됨 · 금액 불일치 (READY → FAILED)
	public void markFailed() {
		validateStatus(PaymentStatus.READY);
		this.status = PaymentStatus.FAILED;
	}

	// 결제 전 취소 · 만료 (READY → CANCELLED)
	public void cancel() {
		validateStatus(PaymentStatus.READY);
		this.status = PaymentStatus.CANCELLED;
		this.cancelledAt = LocalDateTime.now();
	}

	// 환불 (PAID → REFUNDED)
	public void refund() {
		validateStatus(PaymentStatus.PAID);
		this.status = PaymentStatus.REFUNDED;
		this.cancelledAt = LocalDateTime.now();
	}

	private void validateStatus(PaymentStatus expected) {
		if (status != expected) {
			throw new BusinessException(ErrorCode.PAYMENT_STATUS_NOT_UPDATABLE);
		}
	}
}