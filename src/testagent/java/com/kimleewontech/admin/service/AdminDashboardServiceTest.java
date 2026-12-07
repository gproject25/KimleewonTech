package com.kimleewontech.admin.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.BDDMockito.*;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.kimleewontech.admin.dto.response.AdminDailySalesResponse;
import com.kimleewontech.admin.dto.response.AdminDashboardResponse;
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
	@DisplayName("시작일과 종료일이 같으면 하루치만 조회한다")
	void findDashboard_sameDay_returnsSingleDay() {
		// given
		LocalDate day = LocalDate.of(2026, 11, 1);
		OrderSalesInfo summary = OrderSalesInfo.of(0L, 0L, 0L, 0L, List.of());
		given(orderService.findSalesSummary(day, day)).willReturn(summary);

		// when
		AdminDashboardResponse result = adminDashboardService.findDashboard(day, day);

		// then
		assertThat(result.getDaily()).hasSize(1);
		assertThat(result.getDaily().get(0).getDate()).isEqualTo(day);
	}

	@Test
	@DisplayName("종료일이 정확히 시작일 + 1년이면 조회에 성공한다")
	void findDashboard_exactlyOneYear_succeeds() {
		// given
		LocalDate from = LocalDate.of(2025, 11, 1);
		LocalDate to = LocalDate.of(2026, 11, 1);
		OrderSalesInfo summary = OrderSalesInfo.of(0L, 0L, 0L, 0L, List.of());
		given(orderService.findSalesSummary(from, to)).willReturn(summary);

		// when
		AdminDashboardResponse result = adminDashboardService.findDashboard(from, to);

		// then
		assertThat(result.getDaily()).hasSize(366);
		assertThat(result.getDaily().get(0).getDate()).isEqualTo(from);
		assertThat(result.getDaily().get(365).getDate()).isEqualTo(to);
	}

	@Test
	@DisplayName("기간 내 주문이 없으면 합계와 모든 날짜를 0으로 응답한다")
	void findDashboard_noOrders_returnsZeros() {
		// given
		LocalDate from = LocalDate.of(2026, 11, 1);
		LocalDate to = LocalDate.of(2026, 11, 3);
		OrderSalesInfo summary = OrderSalesInfo.of(0L, 0L, 0L, 0L, List.of());
		given(orderService.findSalesSummary(from, to)).willReturn(summary);

		// when
		AdminDashboardResponse result = adminDashboardService.findDashboard(from, to);

		// then
		assertThat(result.getPaidAmount()).isZero();
		assertThat(result.getRefundAmount()).isZero();
		assertThat(result.getSalesAmount()).isZero();
		assertThat(result.getOrderCount()).isZero();
		assertThat(result.getRefundCount()).isZero();
		assertThat(result.getDaily()).hasSize(3);
		assertThat(result.getDaily()).extracting(AdminDailySalesResponse::getSalesAmount)
			.containsOnly(0L);
		assertThat(result.getDaily()).extracting(AdminDailySalesResponse::getOrderCount)
			.containsOnly(0L);
	}

	@Test
	@DisplayName("여러 날에 주문이 있으면 각 날짜의 건수와 매출(결제 - 환불)을 매핑한다")
	void findDashboard_multipleDaysWithOrders_mapsEachDay() {
		// given (11/1, 11/3에 주문, 11/2는 없음)
		LocalDate nov1 = LocalDate.of(2026, 11, 1);
		LocalDate nov2 = LocalDate.of(2026, 11, 2);
		LocalDate nov3 = LocalDate.of(2026, 11, 3);
		OrderSalesInfo summary = OrderSalesInfo.of(50000L, 8000L, 3L, 1L, List.of(
			OrderDailySalesInfo.of(nov1, 20000L, 3000L, 1L),
			OrderDailySalesInfo.of(nov3, 30000L, 5000L, 2L)));
		given(orderService.findSalesSummary(nov1, nov3)).willReturn(summary);

		// when
		AdminDashboardResponse result = adminDashboardService.findDashboard(nov1, nov3);

		// then
		assertThat(result.getPaidAmount()).isEqualTo(50000L);
		assertThat(result.getRefundAmount()).isEqualTo(8000L);
		assertThat(result.getSalesAmount()).isEqualTo(42000L);
		assertThat(result.getDaily()).extracting(AdminDailySalesResponse::getDate)
			.containsExactly(nov1, nov2, nov3);
		assertThat(result.getDaily()).extracting(AdminDailySalesResponse::getSalesAmount)
			.containsExactly(17000L, 0L, 25000L);
		assertThat(result.getDaily()).extracting(AdminDailySalesResponse::getOrderCount)
			.containsExactly(1L, 0L, 2L);
	}

	@Test
	@DisplayName("환불이 결제보다 큰 날이 있으면 매출이 음수가 된다")
	void findDashboard_refundExceedsPaid_returnsNegativeSales() {
		// given
		LocalDate day = LocalDate.of(2026, 11, 1);
		OrderSalesInfo summary = OrderSalesInfo.of(10000L, 15000L, 1L, 1L,
			List.of(OrderDailySalesInfo.of(day, 10000L, 15000L, 1L)));
		given(orderService.findSalesSummary(day, day)).willReturn(summary);

		// when
		AdminDashboardResponse result = adminDashboardService.findDashboard(day, day);

		// then
		assertThat(result.getSalesAmount()).isEqualTo(-5000L);
		assertThat(result.getDaily().get(0).getSalesAmount()).isEqualTo(-5000L);
	}
}
