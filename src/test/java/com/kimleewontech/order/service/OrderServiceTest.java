package com.kimleewontech.order.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.*;

import java.util.Collection;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.kimleewontech.cart.service.CartService;
import com.kimleewontech.order.enums.OrderStatus;
import com.kimleewontech.order.repository.OrderItemRepository;
import com.kimleewontech.order.repository.OrderRepository;
import com.kimleewontech.product.service.ProductService;
import com.kimleewontech.user.service.UserService;

import jakarta.persistence.EntityManager;

// OrderService 단위 테스트 (DB 없이 가짜 Repository로 확인)
@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

	@Mock
	private OrderRepository orderRepository;

	@Mock
	private OrderItemRepository orderItemRepository;

	@Mock
	private ProductService productService;

	@Mock
	private UserService userService;

	@Mock
	private CartService cartService;

	@Mock
	private EntityManager entityManager;

	@InjectMocks
	private OrderService orderService;

	@Test
	void 진행_중인_주문이_있으면_true() {
		// given
		given(orderRepository.existsByUserIdAndStatusIn(eq(1L), anyCollection())).willReturn(true);

		// when & then
		assertThat(orderService.hasOrderInProgress(1L)).isTrue();
	}

	@Test
	void 진행_중인_주문이_없으면_false() {
		// given
		given(orderRepository.existsByUserIdAndStatusIn(eq(2L), anyCollection())).willReturn(false);

		// when & then
		assertThat(orderService.hasOrderInProgress(2L)).isFalse();
	}

	@Test
	@SuppressWarnings("unchecked")
	void 결제대기부터_배송중까지만_진행_중으로_조회() {
		// when
		orderService.hasOrderInProgress(1L);

		// then: 배송완료·환불·만료·취소는 진행 중이 아님
		ArgumentCaptor<Collection<OrderStatus>> captor = ArgumentCaptor.forClass(Collection.class);
		then(orderRepository).should().existsByUserIdAndStatusIn(eq(1L), captor.capture());
		assertThat(captor.getValue()).containsExactlyInAnyOrder(
			OrderStatus.PENDING_PAYMENT, OrderStatus.ORDERED, OrderStatus.PREPARING,
			OrderStatus.READY_TO_SHIP, OrderStatus.SHIPPING);
	}
}
