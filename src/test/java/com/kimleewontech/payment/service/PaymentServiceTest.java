package com.kimleewontech.payment.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.*;

import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.kimleewontech.common.exception.BusinessException;
import com.kimleewontech.common.exception.ErrorCode;
import com.kimleewontech.order.entity.Order;
import com.kimleewontech.payment.entity.Payment;
import com.kimleewontech.payment.enums.PaymentStatus;
import com.kimleewontech.payment.repository.PaymentRepository;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

	@Mock
	private PaymentRepository paymentRepository;

	@InjectMocks
	private PaymentService paymentService;

	@Test
	@DisplayName("결제 생성: 저장하고 portonePaymentId 반환")
	void createPayment() {
		// given
		Order order = mock(Order.class);
		given(paymentRepository.save(any(Payment.class))).willAnswer(invocation -> invocation.getArgument(0));

		// when
		String portonePaymentId = paymentService.createPayment(order);

		// then
		assertThat(portonePaymentId).startsWith("payment-");
		verify(paymentRepository).save(any(Payment.class));
	}

	@Test
	@DisplayName("결제 조회: 없는 portonePaymentId면 PAYMENT_NOT_FOUND")
	void findPayment_notFound() {
		// given
		given(paymentRepository.findByPortonePaymentId("payment-none")).willReturn(Optional.empty());

		// when & then
		assertThatThrownBy(() -> paymentService.findPayment("payment-none"))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode")
			.isEqualTo(ErrorCode.PAYMENT_NOT_FOUND);
	}

	@Test
	@DisplayName("결제 확인 성공: READY → PAID")
	void completePayment() {
		// given
		Payment payment = Payment.create(mock(Order.class));
		String portonePaymentId = payment.getPortonePaymentId();
		given(paymentRepository.findByPortonePaymentId(portonePaymentId)).willReturn(Optional.of(payment));

		// when
		paymentService.completePayment(portonePaymentId, "CARD", LocalDateTime.now());

		// then
		assertThat(payment.getStatus()).isEqualTo(PaymentStatus.PAID);
	}

	@Test
	@DisplayName("환불: 주문 번호로 결제를 찾아 PAID → REFUNDED")
	void refundPayment() {
		// given
		Payment payment = Payment.create(mock(Order.class));
		payment.markPaid("CARD", LocalDateTime.now());
		given(paymentRepository.findByOrderId(1L)).willReturn(Optional.of(payment));

		// when
		paymentService.refundPayment(1L);

		// then
		assertThat(payment.getStatus()).isEqualTo(PaymentStatus.REFUNDED);
	}

	@Test
	@DisplayName("환불: 결제 정보가 없으면 PAYMENT_NOT_FOUND")
	void refundPayment_notFound() {
		// given
		given(paymentRepository.findByOrderId(1L)).willReturn(Optional.empty());

		// when & then
		assertThatThrownBy(() -> paymentService.refundPayment(1L))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode")
			.isEqualTo(ErrorCode.PAYMENT_NOT_FOUND);
	}

	// 주문 만료 -> 결제 상태 변경 (READY -> CANCELLED)
	@Test
	@DisplayName("결제 전 취소: READY 결제를 CANCELLED로 변경")
	void cancelPayment() {
		// given
		Payment payment = Payment.create(mock(Order.class));
		given(paymentRepository.findByOrderId(1L)).willReturn(Optional.of(payment));

		// when
		paymentService.cancelPayment(1L);

		// then
		assertThat(payment.getStatus()).isEqualTo(PaymentStatus.CANCELLED);
	}

	@Test
	@DisplayName("결제 전 취소: 결제 정보가 없으면 예외 없이 넘어감")
	void cancelPayment_noPayment() {
		// given
		given(paymentRepository.findByOrderId(1L)).willReturn(Optional.empty());

		// when & then
		assertThatCode(() -> paymentService.cancelPayment(1L)).doesNotThrowAnyException();
	}

	@Test
	@DisplayName("결제 전 취소: READY가 아니면(FAILED) 상태 그대로")
	void cancelPayment_notReady() {
		// given
		Payment payment = Payment.create(mock(Order.class));
		payment.markFailed();
		given(paymentRepository.findByOrderId(1L)).willReturn(Optional.of(payment));

		// when
		paymentService.cancelPayment(1L);

		// then
		assertThat(payment.getStatus()).isEqualTo(PaymentStatus.FAILED);
	}
}