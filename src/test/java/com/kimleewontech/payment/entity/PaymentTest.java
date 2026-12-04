package com.kimleewontech.payment.entity;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kimleewontech.common.exception.BusinessException;
import com.kimleewontech.common.exception.ErrorCode;
import com.kimleewontech.order.entity.Order;
import com.kimleewontech.payment.enums.PaymentStatus;

class PaymentTest {

	private Payment createReadyPayment() {
		return Payment.create(mock(Order.class));
	}

	@Test
	@DisplayName("결제 생성: READY 상태, portonePaymentId는 payment-로 시작")
	void create() {
		// given
		Order order = mock(Order.class);
		when(order.getTotalAmount()).thenReturn(10000L);

		// when
		Payment payment = Payment.create(order);

		// then
		assertThat(payment.getStatus()).isEqualTo(PaymentStatus.READY);
		assertThat(payment.getPortonePaymentId()).startsWith("payment-");
		assertThat(payment.getAmount()).isEqualTo(10000L);
	}

	@Test
	@DisplayName("결제 생성: 매번 다른 portonePaymentId")
	void create_uniqueId() {
		// given
		Order order = mock(Order.class);

		// when
		Payment first = Payment.create(order);
		Payment second = Payment.create(order);

		// then
		assertThat(first.getPortonePaymentId()).isNotEqualTo(second.getPortonePaymentId());
	}

	@Test
	@DisplayName("결제 확인 성공: READY → PAID, 결제 수단 · 승인 시각 저장")
	void markPaid() {
		// given
		Payment payment = createReadyPayment();
		LocalDateTime approvedAt = LocalDateTime.of(2026, 12, 3, 10, 0);

		// when
		payment.markPaid("CARD", approvedAt);

		// then
		assertThat(payment.getStatus()).isEqualTo(PaymentStatus.PAID);
		assertThat(payment.getMethod()).isEqualTo("CARD");
		assertThat(payment.getApprovedAt()).isEqualTo(approvedAt);
	}

	@Test
	@DisplayName("이미 PAID인 결제를 다시 결제 확인하면 예외")
	void markPaid_alreadyPaid() {
		// given
		Payment payment = createReadyPayment();
		payment.markPaid("CARD", LocalDateTime.now());

		// when & then
		assertThatThrownBy(() -> payment.markPaid("CARD", LocalDateTime.now()))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode")
			.isEqualTo(ErrorCode.PAYMENT_STATUS_NOT_UPDATABLE);
	}

	@Test
	@DisplayName("결제 실패: READY → FAILED")
	void markFailed() {
		// given
		Payment payment = createReadyPayment();

		// when
		payment.markFailed();

		// then
		assertThat(payment.getStatus()).isEqualTo(PaymentStatus.FAILED);
	}

	@Test
	@DisplayName("결제 전 취소: READY → CANCELLED, 취소 시각 저장")
	void cancel() {
		// given
		Payment payment = createReadyPayment();

		// when
		payment.cancel();

		// then
		assertThat(payment.getStatus()).isEqualTo(PaymentStatus.CANCELLED);
		assertThat(payment.getCancelledAt()).isNotNull();
	}

	@Test
	@DisplayName("환불: PAID → REFUNDED, 취소 시각 저장")
	void refund() {
		// given
		Payment payment = createReadyPayment();
		payment.markPaid("CARD", LocalDateTime.now());

		// when
		payment.refund();

		// then
		assertThat(payment.getStatus()).isEqualTo(PaymentStatus.REFUNDED);
		assertThat(payment.getCancelledAt()).isNotNull();
	}

	@Test
	@DisplayName("결제 전(READY)에 환불하면 예외")
	void refund_notPaid() {
		// given
		Payment payment = createReadyPayment();

		// when & then
		assertThatThrownBy(payment::refund)
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode")
			.isEqualTo(ErrorCode.PAYMENT_STATUS_NOT_UPDATABLE);
	}
	
	@Test
	@DisplayName("결제 생성: portonePaymentId는 40자 이하 (KG이니시스 주문번호 제한)")
	void create_idLength() {
		// given
		Order order = mock(Order.class);

		// when
		Payment payment = Payment.create(order);

		// then
		assertThat(payment.getPortonePaymentId()).hasSizeLessThanOrEqualTo(40);
	}
}