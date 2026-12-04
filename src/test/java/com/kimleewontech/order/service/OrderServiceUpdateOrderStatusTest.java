package com.kimleewontech.order.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.BDDMockito.*;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.kimleewontech.common.exception.BusinessException;
import com.kimleewontech.common.exception.ErrorCode;
import com.kimleewontech.order.dto.info.OrderStatusInfo;
import com.kimleewontech.order.entity.Order;
import com.kimleewontech.order.enums.OrderStatus;
import com.kimleewontech.order.repository.OrderRepository;
import com.kimleewontech.user.entity.User;

@ExtendWith(MockitoExtension.class)
class OrderServiceUpdateOrderStatusTest {

	private static final Long ORDER_ID = 1L;

	@Mock
	private OrderRepository orderRepository;

	@InjectMocks
	private OrderService orderService;

	private Order order(OrderStatus status) {
		Order order = Order.create(mock(User.class), 30000L, "서울시 강남구");
		ReflectionTestUtils.setField(order, "status", status);
		return order;
	}

	@ParameterizedTest
	@CsvSource({
		"ORDERED, PREPARING",
		"PREPARING, READY_TO_SHIP",
		"READY_TO_SHIP, SHIPPING",
		"SHIPPING, DELIVERED"
	})
	void 주문_상태는_다음_단계로_한_단계씩_바뀐다(OrderStatus current, OrderStatus next) {
		given(orderRepository.findById(ORDER_ID)).willReturn(Optional.of(order(current)));

		OrderStatusInfo info = orderService.updateOrderStatus(ORDER_ID);

		assertThat(info.getStatus()).isEqualTo(next);
	}

	@ParameterizedTest
	@EnumSource(value = OrderStatus.class, names = {"PENDING_PAYMENT", "DELIVERED", "REFUNDED", "EXPIRED", "CANCELLED"})
	void 다음_단계가_없는_상태는_변경할_수_없다(OrderStatus status) {
		Order order = order(status);
		given(orderRepository.findById(ORDER_ID)).willReturn(Optional.of(order));

		assertThatThrownBy(() -> orderService.updateOrderStatus(ORDER_ID))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode").isEqualTo(ErrorCode.ORDER_STATUS_NOT_UPDATABLE);
		assertThat(order.getStatus()).isEqualTo(status);
	}

	@Test
	void 없는_주문이면_404() {
		given(orderRepository.findById(ORDER_ID)).willReturn(Optional.empty());

		assertThatThrownBy(() -> orderService.updateOrderStatus(ORDER_ID))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode").isEqualTo(ErrorCode.ORDER_NOT_FOUND);
	}
}
