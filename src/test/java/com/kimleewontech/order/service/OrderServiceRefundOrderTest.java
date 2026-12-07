package com.kimleewontech.order.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.BDDMockito.*;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.kimleewontech.common.exception.BusinessException;
import com.kimleewontech.common.exception.ErrorCode;
import com.kimleewontech.order.entity.Order;
import com.kimleewontech.order.entity.OrderItem;
import com.kimleewontech.order.enums.OrderStatus;
import com.kimleewontech.order.repository.OrderItemRepository;
import com.kimleewontech.order.repository.OrderRepository;
import com.kimleewontech.product.entity.Product;
import com.kimleewontech.product.service.ProductService;
import com.kimleewontech.user.entity.User;

// 환불 7번 화살표: 다시 조회 → 주문 REFUNDED + refundedAt → 재고 복구
@ExtendWith(MockitoExtension.class)
class OrderServiceRefundOrderTest {

	private static final Long ORDER_ID = 1L;
	private static final Long USER_ID = 10L;

	@Mock
	private OrderRepository orderRepository;

	@Mock
	private OrderItemRepository orderItemRepository;

	@Mock
	private ProductService productService;

	@InjectMocks
	private OrderService orderService;

	// 원하는 상태의 주문 만들기 (status는 setter가 없어서 테스트에서만 직접 넣음)
	private Order order(OrderStatus status) {
		Order order = Order.create(mock(User.class), 30000L, "서울시 강남구");
		ReflectionTestUtils.setField(order, "status", status);
		return order;
	}

	private OrderItem orderItem(Order order, Long productId, int quantity) {
		Product product = mock(Product.class);
		given(product.getId()).willReturn(productId);
		return OrderItem.create(order, product, "상품" + productId, 10000L, quantity);
	}

	// 이름, 상태 변경: 이제 환불처리중(선점된) 주문만 환불완료가 됩니다.
	@Test
	void 환불처리중_주문을_환불하면_환불완료가_되고_재고가_복구된다() {
		// given: 환불처리중 주문 + 주문 항목 2개
		Order order = order(OrderStatus.REFUND_REQUESTED);
		given(orderRepository.findByIdAndUser_Id(ORDER_ID, USER_ID)).willReturn(Optional.of(order));
		List<OrderItem> orderItems = List.of(orderItem(order, 100L, 2), orderItem(order, 200L, 3));
		given(orderItemRepository.findAllByOrder_IdOrderByProduct_IdAsc(ORDER_ID)).willReturn(orderItems);

		// when
		Order refundedOrder = orderService.refundOrder(ORDER_ID, USER_ID);

		// then: 주문 REFUNDED + refundedAt, 주문 수량만큼 재고 복구
		assertThat(refundedOrder.getStatus()).isEqualTo(OrderStatus.REFUNDED);
		assertThat(refundedOrder.getRefundedAt()).isNotNull();
		then(productService).should().restoreStock(100L, 2);
		then(productService).should().restoreStock(200L, 3);
	}

	// 환불처리중을 거치지 않은 주문(주문완료)은 바로 환불완료로 바꿀 수 없습니다.
	@Test
	void 환불_선점_없이_주문완료_주문을_환불완료로_바꿀_수_없다() {
		given(orderRepository.findByIdAndUser_Id(ORDER_ID, USER_ID))
			.willReturn(Optional.of(order(OrderStatus.ORDERED)));

		assertThatThrownBy(() -> orderService.refundOrder(ORDER_ID, USER_ID))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode").isEqualTo(ErrorCode.NOT_REFUNDABLE);
		then(productService).shouldHaveNoInteractions();
	}

	@Test
	void 배송준비중_주문은_환불할_수_없고_재고도_그대로다() {
		// given: 배송준비중 주문
		given(orderRepository.findByIdAndUser_Id(ORDER_ID, USER_ID))
			.willReturn(Optional.of(order(OrderStatus.READY_TO_SHIP)));

		// when & then: 409 NOT_REFUNDABLE, 재고 복구 안 함
		assertThatThrownBy(() -> orderService.refundOrder(ORDER_ID, USER_ID))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode").isEqualTo(ErrorCode.NOT_REFUNDABLE);
		then(productService).shouldHaveNoInteractions();
	}
}