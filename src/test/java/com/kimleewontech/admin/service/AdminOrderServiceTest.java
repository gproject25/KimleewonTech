package com.kimleewontech.admin.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.BDDMockito.*;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import com.kimleewontech.admin.dto.response.AdminOrderFindResponse;
import com.kimleewontech.common.response.PageResponse;
import com.kimleewontech.order.dto.info.OrderAdminInfo;
import com.kimleewontech.order.enums.OrderStatus;
import com.kimleewontech.order.service.OrderService;

@ExtendWith(MockitoExtension.class)
class AdminOrderServiceTest {

	@Mock
	private OrderService orderService;

	@InjectMocks
	private AdminOrderService adminOrderService;

	@Test
	void 관리자주문목록_공통_페이지_응답으로_변환() {
		// given
		Pageable pageable = PageRequest.of(0, 20);
		OrderAdminInfo info = mock(OrderAdminInfo.class);
		given(info.getOrderId()).willReturn(1L);
		given(info.getNextStatus()).willReturn(OrderStatus.PREPARING);
		given(orderService.findAdminOrders("kim", OrderStatus.ORDERED, pageable))
			.willReturn(new PageImpl<>(List.of(info), pageable, 1));

		// when
		PageResponse<AdminOrderFindResponse> result = adminOrderService.findOrders("kim", OrderStatus.ORDERED,
			pageable);

		// then
		assertThat(result.getCurrentPage()).isEqualTo(1);
		assertThat(result.getTotalElements()).isEqualTo(1);
		assertThat(result.getContent().get(0).getOrderId()).isEqualTo(1L);
		assertThat(result.getContent().get(0).getNextStatus()).isEqualTo(OrderStatus.PREPARING);
	}
}