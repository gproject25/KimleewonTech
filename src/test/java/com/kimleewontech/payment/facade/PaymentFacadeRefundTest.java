package com.kimleewontech.payment.facade;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;

import com.kimleewontech.common.exception.BusinessException;
import com.kimleewontech.common.exception.ErrorCode;
import com.kimleewontech.order.entity.Order;
import com.kimleewontech.order.enums.OrderStatus;
import com.kimleewontech.order.service.OrderService;
import com.kimleewontech.payment.dto.request.PaymentRefundRequest;
import com.kimleewontech.payment.dto.response.PaymentRefundResponse;
import com.kimleewontech.payment.entity.Payment;
import com.kimleewontech.payment.entity.Refund;
import com.kimleewontech.payment.gateway.PaymentGateway;
import com.kimleewontech.payment.service.PaymentService;

// 환불 전체 흐름: 조회 → PortOne 취소 → DB 변경 (PortOne은 가짜로 바꿔서 테스트)
@ExtendWith(MockitoExtension.class)
class PaymentFacadeRefundTest {

	private static final Long ORDER_ID = 1L;
	private static final Long USER_ID = 10L;
	private static final String PORTONE_PAYMENT_ID = "payment-test";
	private static final String REASON = "단순 변심";

	@Mock
	private OrderService orderService;

	@Mock
	private PaymentService paymentService;

	@Mock
	private PaymentGateway paymentGateway; // 가짜 PortOne

	@Mock
	private TransactionTemplate transactionTemplate;

	@InjectMocks
	private PaymentFacade paymentFacade;

	// 요청 DTO는 setter가 없어서 테스트에서만 직접 값을 넣음
	private PaymentRefundRequest request() {
		PaymentRefundRequest request = new PaymentRefundRequest();
		ReflectionTestUtils.setField(request, "orderId", ORDER_ID);
		ReflectionTestUtils.setField(request, "reason", REASON);
		return request;
	}

	// 1단계 조회 결과 준비: 주문 · 결제 상태를 원하는 대로
	private Order givenOrderAndPayment(boolean refundable, boolean paid) {
		Order order = mock(Order.class);
		given(order.getId()).willReturn(ORDER_ID);
		given(order.isRefundable()).willReturn(refundable);
		given(orderService.findMyOrder(ORDER_ID, USER_ID)).willReturn(order);

		Payment payment = mock(Payment.class);
		lenient().when(payment.isPaid()).thenReturn(paid);
		lenient().when(payment.getPortonePaymentId()).thenReturn(PORTONE_PAYMENT_ID);
		given(paymentService.findPaymentByOrderId(ORDER_ID)).willReturn(payment);
		return order;
	}

	@Test
	void 환불_가능하면_PortOne_취소_후_DB를_바꾸고_환불_결과를_돌려준다() {
		// given: 주문완료 + 결제 PAID
		Order order = givenOrderAndPayment(true, true);
		given(order.getStatus()).willReturn(OrderStatus.REFUNDED);

		// TransactionTemplate 가짜: 넘겨받은 블록을 그대로 실행
		given(transactionTemplate.execute(any()))
			.willAnswer(invocation -> ((TransactionCallback<?>)invocation.getArgument(0)).doInTransaction(null));
		given(orderService.refundOrder(ORDER_ID, USER_ID)).willReturn(order);
		given(paymentService.createRefund(order, REASON)).willReturn(Refund.create(order, 30000L, REASON));

		// when
		PaymentRefundResponse response = paymentFacade.refund(USER_ID, request());

		// then: 응답 값
		assertThat(response.getOrderId()).isEqualTo(ORDER_ID);
		assertThat(response.getStatus()).isEqualTo(OrderStatus.REFUNDED);
		assertThat(response.getRefundAmount()).isEqualTo(30000L);
		assertThat(response.getRefundedAt()).isNotNull();

		// then: 순서 확인 - PortOne 취소(5번)가 DB 변경(7번)보다 먼저 (의사결정 5번)
		InOrder inOrder = inOrder(paymentGateway, orderService);
		inOrder.verify(paymentGateway).cancelPayment(PORTONE_PAYMENT_ID, REASON);
		inOrder.verify(orderService).refundOrder(ORDER_ID, USER_ID);
		then(paymentService).should().refundPayment(ORDER_ID); // 8번
	}

	@Test
	void 환불할_수_없는_주문이면_409이고_PortOne을_부르지_않는다() {
		// given: 배송 시작 등으로 환불 불가
		givenOrderAndPayment(false, true);

		// when & then
		assertThatThrownBy(() -> paymentFacade.refund(USER_ID, request()))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode").isEqualTo(ErrorCode.NOT_REFUNDABLE);
		then(paymentGateway).shouldHaveNoInteractions();
		then(transactionTemplate).shouldHaveNoInteractions();
	}

	@Test
	void 결제가_PAID가_아니면_409이고_PortOne을_부르지_않는다() {
		// given: 주문 상태는 괜찮지만 결제 완료 아님
		givenOrderAndPayment(true, false);

		// when & then
		assertThatThrownBy(() -> paymentFacade.refund(USER_ID, request()))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode").isEqualTo(ErrorCode.NOT_REFUNDABLE);
		then(paymentGateway).shouldHaveNoInteractions();
	}

	@Test
	void PortOne_취소가_실패하면_502이고_DB는_바꾸지_않는다() {
		// given: 환불 가능하지만 PortOne 취소 실패
		givenOrderAndPayment(true, true);
		willThrow(new BusinessException(ErrorCode.PAYMENT_CANCEL_FAILED))
			.given(paymentGateway).cancelPayment(PORTONE_PAYMENT_ID, REASON);

		// when & then: 502, 3단계(DB 변경) 실행 안 함
		assertThatThrownBy(() -> paymentFacade.refund(USER_ID, request()))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode").isEqualTo(ErrorCode.PAYMENT_CANCEL_FAILED);
		then(transactionTemplate).shouldHaveNoInteractions();
		then(orderService).should(never()).refundOrder(any(), any());
	}
}