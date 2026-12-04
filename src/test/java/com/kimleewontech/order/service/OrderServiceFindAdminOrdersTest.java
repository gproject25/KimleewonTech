package com.kimleewontech.order.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.BDDMockito.*;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import com.kimleewontech.order.dto.info.OrderAdminInfo;
import com.kimleewontech.order.entity.Order;
import com.kimleewontech.order.enums.OrderStatus;
import com.kimleewontech.order.repository.OrderRepository;
import com.kimleewontech.user.entity.User;

@ExtendWith(MockitoExtension.class)
class OrderServiceFindAdminOrdersTest {

	@Mock
	private OrderRepository orderRepository;

	@InjectMocks
	private OrderService orderService;

	@Test
	void 관리자주문목록_검색어를_이스케이프하고_주문정보로_변환() {
		// given (검색어 앞뒤 공백 제거, _는 글자 그대로 검색되게 \_로)
		Pageable pageable = PageRequest.of(0, 20);
		Order order = mockOrder(OrderStatus.ORDERED);
		given(orderRepository.findAdminOrders("ORD\\_1", null, pageable))
			.willReturn(new PageImpl<>(List.of(order), pageable, 1));

		// when
		Page<OrderAdminInfo> result = orderService.findAdminOrders("  ORD_1  ", null, pageable);

		// then
		assertThat(result.getTotalElements()).isEqualTo(1);
		OrderAdminInfo info = result.getContent().get(0);
		assertThat(info.getOrderId()).isEqualTo(1L);
		assertThat(info.getUserEmail()).isEqualTo("spa@example.com");
		assertThat(info.getTotalAmount()).isEqualTo(32500L);
		assertThat(info.getStatus()).isEqualTo(OrderStatus.ORDERED);
		assertThat(info.getNextStatus()).isEqualTo(OrderStatus.PREPARING);
	}

	@Test
	void 관리자주문목록_배송완료_주문은_다음상태가_null() {
		// given
		Pageable pageable = PageRequest.of(0, 20);
		Order order = mockOrder(OrderStatus.DELIVERED);
		given(orderRepository.findAdminOrders(null, OrderStatus.DELIVERED, pageable))
			.willReturn(new PageImpl<>(List.of(order), pageable, 1));

		// when
		Page<OrderAdminInfo> result = orderService.findAdminOrders(null, OrderStatus.DELIVERED, pageable);

		// then
		assertThat(result.getContent().get(0).getNextStatus()).isNull();
	}

	// 테스트용 주문 (Order는 생성 규칙이 복잡해서 필요한 getter만 정해 둠)
	private Order mockOrder(OrderStatus status) {
		User user = mock(User.class);
		given(user.getEmail()).willReturn("spa@example.com");

		Order order = mock(Order.class);
		given(order.getId()).willReturn(1L);
		given(order.getOrderNumber()).willReturn("20261201120000-000000000001");
		given(order.getUser()).willReturn(user);
		given(order.getTotalAmount()).willReturn(32500L);
		given(order.getStatus()).willReturn(status);
		given(order.getCreatedAt()).willReturn(LocalDateTime.of(2026, 12, 1, 12, 0));
		return order;
	}
}