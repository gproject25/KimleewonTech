package com.kimleewontech.payment.facade;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.*;

import java.time.LocalDateTime;
import java.util.function.Consumer;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;

import com.kimleewontech.common.exception.BusinessException;
import com.kimleewontech.common.exception.ErrorCode;
import com.kimleewontech.order.entity.Order;
import com.kimleewontech.order.service.OrderService;
import com.kimleewontech.payment.dto.info.PaymentGatewayInfo;
import com.kimleewontech.payment.dto.response.PaymentConfirmResponse;
import com.kimleewontech.payment.entity.Payment;
import com.kimleewontech.payment.gateway.PaymentGateway;
import com.kimleewontech.payment.service.PaymentService;

@ExtendWith(MockitoExtension.class)
class PaymentFacadeTest {

	private static final Long USER_ID = 1L;
	private static final Long ORDER_ID = 10L;
	private static final String PAYMENT_ID = "payment-test";
	private static final Long AMOUNT = 32500L;
	private static final LocalDateTime PAID_AT = LocalDateTime.of(2026, 12, 3, 14, 31, 10);

	@Mock
	private PaymentService paymentService;

	@Mock
	private OrderService orderService;

	@Mock
	private PaymentGateway paymentGateway;

	@Mock
	private TransactionTemplate transactionTemplate;

	@InjectMocks
	private PaymentFacade paymentFacade;

	private Payment payment;
	private Order order;

	@BeforeEach
	void setUp() {
		payment = mock(Payment.class);
		order = mock(Order.class);
		given(paymentService.findPayment(PAYMENT_ID)).willReturn(payment);
		given(orderService.findMyOrder(ORDER_ID, USER_ID)).willReturn(order);
	}

	@Test
	@DisplayName("결제 확인 성공: 주문완료 → 결제완료 순서로 처리하고 응답 반환")
	void confirmPayment() {
		// given
		given(payment.getOrder()).willReturn(order);
		given(order.getId()).willReturn(ORDER_ID);
		given(payment.getAmount()).willReturn(AMOUNT);
		given(paymentGateway.getPayment(PAYMENT_ID))
			.willReturn(PaymentGatewayInfo.of(PAYMENT_ID, "PAID", AMOUNT, "CARD", PAID_AT));
		willAnswer(invocation -> {
			Consumer<TransactionStatus> action = invocation.getArgument(0);
			action.accept(mock(TransactionStatus.class));
			return null;
		}).given(transactionTemplate).executeWithoutResult(any());
		given(orderService.completeOrderIfPending(ORDER_ID, PAID_AT)).willReturn(1);

		// when
		PaymentConfirmResponse response = paymentFacade.confirmPayment(USER_ID, ORDER_ID, PAYMENT_ID);

		// then
		InOrder inOrder = inOrder(orderService, paymentService);
		inOrder.verify(orderService).completeOrderIfPending(ORDER_ID, PAID_AT);
		inOrder.verify(paymentService).completePayment(PAYMENT_ID, "CARD", PAID_AT);
		assertThat(response.getOrderId()).isEqualTo(ORDER_ID);
	}

	@Test
	@DisplayName("결제 확인: 주문이 이미 처리됐으면(0건) 결제는 바꾸지 않고 응답 반환")
	void confirmPayment_alreadyCompleted() {
		// given
		given(payment.getOrder()).willReturn(order);
		given(order.getId()).willReturn(ORDER_ID);
		given(payment.getAmount()).willReturn(AMOUNT);
		given(paymentGateway.getPayment(PAYMENT_ID))
			.willReturn(PaymentGatewayInfo.of(PAYMENT_ID, "PAID", AMOUNT, "CARD", PAID_AT));
		willAnswer(invocation -> {
			Consumer<TransactionStatus> action = invocation.getArgument(0);
			action.accept(mock(TransactionStatus.class));
			return null;
		}).given(transactionTemplate).executeWithoutResult(any());
		given(orderService.completeOrderIfPending(ORDER_ID, PAID_AT)).willReturn(0);

		// when
		PaymentConfirmResponse response = paymentFacade.confirmPayment(USER_ID, ORDER_ID, PAYMENT_ID);

		// then
		verify(paymentService, never()).completePayment(any(), any(), any());
		assertThat(response.getOrderId()).isEqualTo(ORDER_ID);
	}

	@Test
	@DisplayName("결제 확인: 결제의 주문과 요청 주문이 다르면 PAYMENT_NOT_FOUND, PortOne 조회 안 함")
	void confirmPayment_orderMismatch() {
		// given
		Order otherOrder = mock(Order.class);
		given(payment.getOrder()).willReturn(otherOrder);
		given(otherOrder.getId()).willReturn(99L);
		given(order.getId()).willReturn(ORDER_ID);

		// when & then
		assertThatThrownBy(() -> paymentFacade.confirmPayment(USER_ID, ORDER_ID, PAYMENT_ID))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode")
			.isEqualTo(ErrorCode.PAYMENT_NOT_FOUND);
		verify(paymentGateway, never()).getPayment(any());
	}

	@Test
	@DisplayName("결제 확인: PortOne 상태가 PAID가 아니면 PAYMENT_NOT_PAID, 상태 변경 안 함")
	void confirmPayment_notPaid() {
		// given
		given(payment.getOrder()).willReturn(order);
		given(order.getId()).willReturn(ORDER_ID);
		given(paymentGateway.getPayment(PAYMENT_ID))
			.willReturn(PaymentGatewayInfo.of(PAYMENT_ID, "READY", AMOUNT, null, null));

		// when & then
		assertThatThrownBy(() -> paymentFacade.confirmPayment(USER_ID, ORDER_ID, PAYMENT_ID))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode")
			.isEqualTo(ErrorCode.PAYMENT_NOT_PAID);
		verify(transactionTemplate, never()).executeWithoutResult(any());
	}

	@Test
	@DisplayName("결제 확인: PortOne 금액과 DB 금액이 다르면 AMOUNT_MISMATCH, 상태 변경 안 함")
	void confirmPayment_amountMismatch() {
		// given
		given(payment.getOrder()).willReturn(order);
		given(order.getId()).willReturn(ORDER_ID);
		given(payment.getAmount()).willReturn(AMOUNT);
		given(paymentGateway.getPayment(PAYMENT_ID))
			.willReturn(PaymentGatewayInfo.of(PAYMENT_ID, "PAID", 1000L, "CARD", PAID_AT));

		// when & then
		assertThatThrownBy(() -> paymentFacade.confirmPayment(USER_ID, ORDER_ID, PAYMENT_ID))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode")
			.isEqualTo(ErrorCode.AMOUNT_MISMATCH);
		verify(transactionTemplate, never()).executeWithoutResult(any());
	}
}
