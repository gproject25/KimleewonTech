package com.kimleewontech.order.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.*;

import java.time.LocalDateTime;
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
import com.kimleewontech.common.security.auth.AuthMember;
import com.kimleewontech.order.dto.response.OrderCancelResponse;
import com.kimleewontech.order.entity.Order;
import com.kimleewontech.order.entity.OrderItem;
import com.kimleewontech.order.enums.OrderStatus;
import com.kimleewontech.order.repository.OrderItemRepository;
import com.kimleewontech.order.repository.OrderRepository;
import com.kimleewontech.payment.service.PaymentService;
import com.kimleewontech.product.entity.Product;
import com.kimleewontech.product.service.ProductService;
import com.kimleewontech.user.entity.User;

@ExtendWith(MockitoExtension.class)
class OrderServiceCancelOrderTest {

	private static final Long ORDER_ID = 1L;
	private static final Long MEMBER_ID = 10L;

	@Mock
	private OrderRepository orderRepository;

	@Mock
	private OrderItemRepository orderItemRepository;

	@Mock
	private ProductService productService;

	@InjectMocks
	private OrderService orderService;

	@Mock
	private PaymentService paymentService;

	private final AuthMember member = mock(AuthMember.class);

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

	@Test
	void 결제대기_주문을_취소하면_취소상태가_되고_재고가_복구된다() {
		Order cancelledOrder = order(OrderStatus.CANCELLED);
		ReflectionTestUtils.setField(cancelledOrder, "cancelledAt", LocalDateTime.now());
		given(member.getMemberId()).willReturn(MEMBER_ID);
		given(orderRepository.cancelMyOrderIfPending(eq(ORDER_ID), eq(MEMBER_ID), any(LocalDateTime.class)))
			.willReturn(1);
		List<OrderItem> orderItems = List.of(orderItem(cancelledOrder, 100L, 2), orderItem(cancelledOrder, 200L, 3));
		given(orderItemRepository.findAllByOrder_IdOrderByProduct_IdAsc(ORDER_ID)).willReturn(orderItems);
		given(orderRepository.findByIdAndUser_Id(ORDER_ID, MEMBER_ID)).willReturn(Optional.of(cancelledOrder));

		OrderCancelResponse response = orderService.cancelOrder(ORDER_ID, member);

		assertThat(response.getStatus()).isEqualTo(OrderStatus.CANCELLED);
		assertThat(response.getCancelledAt()).isNotNull();
		then(productService).should().restoreStock(100L, 2);
		then(productService).should().restoreStock(200L, 3);
	}

	@Test
	void 결제대기가_아닌_주문은_취소할_수_없고_재고도_그대로다() {
		given(member.getMemberId()).willReturn(MEMBER_ID);
		given(orderRepository.cancelMyOrderIfPending(eq(ORDER_ID), eq(MEMBER_ID), any(LocalDateTime.class)))
			.willReturn(0);
		given(orderRepository.findByIdAndUser_Id(ORDER_ID, MEMBER_ID))
			.willReturn(Optional.of(order(OrderStatus.ORDERED)));

		assertThatThrownBy(() -> orderService.cancelOrder(ORDER_ID, member))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode").isEqualTo(ErrorCode.ORDER_NOT_CANCELLABLE);
		then(productService).shouldHaveNoInteractions();
		then(orderItemRepository).shouldHaveNoInteractions();
	}

	@Test
	void 없거나_다른_회원의_주문을_취소하면_404() {
		given(member.getMemberId()).willReturn(MEMBER_ID);
		given(orderRepository.cancelMyOrderIfPending(eq(ORDER_ID), eq(MEMBER_ID), any(LocalDateTime.class)))
			.willReturn(0);
		given(orderRepository.findByIdAndUser_Id(ORDER_ID, MEMBER_ID)).willReturn(Optional.empty());

		assertThatThrownBy(() -> orderService.cancelOrder(ORDER_ID, member))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode").isEqualTo(ErrorCode.ORDER_NOT_FOUND);
		then(productService).shouldHaveNoInteractions();
	}
}
