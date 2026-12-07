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

// 환불 전체 흐름: 조회 → 환불처리중으로 바꾸기 → PortOne 취소 → DB 변경 (PortOne은 가짜로 바꿔서 테스트)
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
		// 첫 번째(원래 상태 기억)는 주문완료, 그다음(응답 만들 때)부터는 환불완료
		given(order.getStatus()).willReturn(OrderStatus.ORDERED, OrderStatus.REFUNDED);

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

		// then: 순서 확인 - 환불처리중으로 바꾸기 → PortOne 취소 → DB 변경
		InOrder inOrder = inOrder(orderService, paymentGateway);
		inOrder.verify(orderService).requestRefund(ORDER_ID, OrderStatus.ORDERED);
		inOrder.verify(paymentGateway).cancelPayment(PORTONE_PAYMENT_ID, REASON);
		inOrder.verify(orderService).refundOrder(ORDER_ID, USER_ID);
		then(paymentService).should().refundPayment(ORDER_ID); // 8번
		// 성공했으니 되돌리기는 안합니다.
		then(orderService).should(never()).cancelRefundRequest(any(), any());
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

	// 환불 확인 후 PortOne 호출 전에 관리자가 상태를 바꾼 경우: 환불처리중으로 못 바꾸니 돈이 나가지 않음
	@Test
	void 조회한_뒤_관리자가_상태를_먼저_바꾸면_409이고_PortOne을_부르지_않는다() {
		// given: 조회할 땐 상품준비중이라 환불 가능
		Order order = givenOrderAndPayment(true, true);
		given(order.getStatus()).willReturn(OrderStatus.PREPARING);
		// 그사이 관리자가 배송준비중으로 바꿔서, 환불처리중으로 바꾸기가 0건 → NOT_REFUNDABLE
		willThrow(new BusinessException(ErrorCode.NOT_REFUNDABLE))
			.given(orderService).requestRefund(ORDER_ID, OrderStatus.PREPARING);

		// when & then: 409, 돈이 나가지 않음 (PortOne 호출 X, DB 변경 X)
		assertThatThrownBy(() -> paymentFacade.refund(USER_ID, request()))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode").isEqualTo(ErrorCode.NOT_REFUNDABLE);
		then(paymentGateway).shouldHaveNoInteractions();
		then(transactionTemplate).shouldHaveNoInteractions();
		then(orderService).should(never()).cancelRefundRequest(any(), any());
	}

	@Test
	void PortOne_취소가_실패하면_502이고_원래_상태로_되돌린다() { // 이름 변경
		// given: 환불 가능하지만 PortOne 취소 실패
		Order order = givenOrderAndPayment(true, true);
		given(order.getStatus()).willReturn(OrderStatus.ORDERED); // 원래 상태
		willThrow(new BusinessException(ErrorCode.PAYMENT_CANCEL_FAILED))
			.given(paymentGateway).cancelPayment(PORTONE_PAYMENT_ID, REASON);

		// when & then: 502, 3단계(DB 변경) 실행 안 함
		assertThatThrownBy(() -> paymentFacade.refund(USER_ID, request()))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode").isEqualTo(ErrorCode.PAYMENT_CANCEL_FAILED);
		then(transactionTemplate).shouldHaveNoInteractions();
		then(orderService).should(never()).refundOrder(any(), any());

		// 환불처리중 → 주문완료로 되돌렸는지 (순서: 바꾸기 → PortOne 실패 → 되돌리기)
		InOrder inOrder = inOrder(orderService, paymentGateway);
		inOrder.verify(orderService).requestRefund(ORDER_ID, OrderStatus.ORDERED);
		inOrder.verify(paymentGateway).cancelPayment(PORTONE_PAYMENT_ID, REASON);
		inOrder.verify(orderService).cancelRefundRequest(ORDER_ID, OrderStatus.ORDERED);
	}
}