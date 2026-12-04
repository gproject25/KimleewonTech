package com.kimleewontech.admin.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.BDDMockito.*;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.kimleewontech.admin.dto.response.AdminDailySalesResponse;
import com.kimleewontech.admin.dto.response.AdminDashboardResponse;
import com.kimleewontech.common.exception.BusinessException;
import com.kimleewontech.common.exception.ErrorCode;
import com.kimleewontech.order.dto.info.OrderDailySalesInfo;
import com.kimleewontech.order.dto.info.OrderSalesInfo;
import com.kimleewontech.order.service.OrderService;

@ExtendWith(MockitoExtension.class)
class AdminDashboardServiceTest {

	@Mock
	private OrderService orderService;

	@InjectMocks
	private AdminDashboardService adminDashboardService;

	@Test
	void 대시보드_주문없는날은_0으로_채우고_매출은_결제에서_환불을_뺌() {
		// given (11/1 ~ 11/3 중 11/2에만 주문)
		LocalDate from = LocalDate.of(2026, 11, 1);
		LocalDate to = LocalDate.of(2026, 11, 3);
		LocalDate nov2 = LocalDate.of(2026, 11, 2);
		OrderSalesInfo summary = OrderSalesInfo.of(30000L, 5000L, 2L, 1L,
			List.of(OrderDailySalesInfo.of(nov2, 30000L, 5000L, 2L)));
		given(orderService.findSalesSummary(from, to)).willReturn(summary);

		// when
		AdminDashboardResponse result = adminDashboardService.findDashboard(from, to);

		// then (기간 합계)
		assertThat(result.getSalesAmount()).isEqualTo(25000L);
		assertThat(result.getPaidAmount()).isEqualTo(30000L);
		assertThat(result.getRefundAmount()).isEqualTo(5000L);
		assertThat(result.getOrderCount()).isEqualTo(2L);
		assertThat(result.getRefundCount()).isEqualTo(1L);

		// then (11/1 ~ 11/3 모든 날짜, 빈 날은 0)
		List<AdminDailySalesResponse> daily = result.getDaily();
		assertThat(daily).extracting(AdminDailySalesResponse::getDate)
			.containsExactly(from, nov2, to);
		assertThat(daily).extracting(AdminDailySalesResponse::getSalesAmount)
			.containsExactly(0L, 25000L, 0L);
		assertThat(daily).extracting(AdminDailySalesResponse::getOrderCount)
			.containsExactly(0L, 2L, 0L);
	}

	@Test
	void 대시보드_시작일이_종료일보다_늦으면_DASHBOARD_PERIOD_INVALID() {
		// given
		LocalDate from = LocalDate.of(2026, 11, 30);
		LocalDate to = LocalDate.of(2026, 11, 1);

		// when & then
		assertThatThrownBy(() -> adminDashboardService.findDashboard(from, to))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode")
			.isEqualTo(ErrorCode.DASHBOARD_PERIOD_INVALID);
		then(orderService).shouldHaveNoInteractions();
	}

	@Test
	void 대시보드_1년을_넘으면_DASHBOARD_PERIOD_INVALID() {
		// given (2025-11-01 + 1년 = 2026-11-01, 하루 더 넘김)
		LocalDate from = LocalDate.of(2025, 11, 1);
		LocalDate to = LocalDate.of(2026, 11, 2);

		// when & then
		assertThatThrownBy(() -> adminDashboardService.findDashboard(from, to))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode")
			.isEqualTo(ErrorCode.DASHBOARD_PERIOD_INVALID);
		then(orderService).shouldHaveNoInteractions();
	}
}