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
	@DisplayName("주문이 있는 날은 집계 값으로, 없는 날은 0으로 채워 조회한다")
	void findDashboard_withAndWithoutOrders_fillsEmptyDaysWithZero() {
		// given
		LocalDate from = LocalDate.of(2026, 11, 1);
		LocalDate to = LocalDate.of(2026, 11, 3);
		LocalDate nov2 = LocalDate.of(2026, 11, 2);
		OrderSalesInfo summary = OrderSalesInfo.of(30000L, 5000L, 2L, 1L,
			List.of(OrderDailySalesInfo.of(nov2, 30000L, 5000L, 2L)));
		given(orderService.findSalesSummary(from, to)).willReturn(summary);

		// when
		AdminDashboardResponse result = adminDashboardService.findDashboard(from, to);

		// then
		assertThat(result.getFrom()).isEqualTo(from);
		assertThat(result.getTo()).isEqualTo(to);
		assertThat(result.getPaidAmount()).isEqualTo(30000L);
		assertThat(result.getRefundAmount()).isEqualTo(5000L);
		assertThat(result.getOrderCount()).isEqualTo(2L);
		assertThat(result.getRefundCount()).isEqualTo(1L);
		assertThat(result.getDaily()).extracting(AdminDailySalesResponse::getDate)
			.containsExactly(from, nov2, to);
		assertThat(result.getDaily()).extracting(AdminDailySalesResponse::getSalesAmount)
			.containsExactly(0L, 25000L, 0L);
		assertThat(result.getDaily()).extracting(AdminDailySalesResponse::getOrderCount)
			.containsExactly(0L, 2L, 0L);
	}

	@Test
	@DisplayName("기간 매출은 결제 금액에서 환불 금액을 뺀 값이다")
	void findDashboard_salesAmount_isPaidMinusRefund() {
		// given
		LocalDate from = LocalDate.of(2026, 11, 1);
		LocalDate to = LocalDate.of(2026, 11, 2);
		OrderSalesInfo summary = OrderSalesInfo.of(50000L, 12000L, 3L, 1L,
			List.of(OrderDailySalesInfo.of(from, 20000L, 12000L, 1L),
				OrderDailySalesInfo.of(to, 30000L, 0L, 2L)));
		given(orderService.findSalesSummary(from, to)).willReturn(summary);

		// when
		AdminDashboardResponse result = adminDashboardService.findDashboard(from, to);

		// then
		assertThat(result.getSalesAmount()).isEqualTo(38000L);
		assertThat(result.getDaily()).extracting(AdminDailySalesResponse::getSalesAmount)
			.containsExactly(8000L, 30000L);
	}

	@Test
	@DisplayName("하루만 조회하면 하루치 daily 한 건을 반환한다")
	void findDashboard_sameFromAndTo_returnsSingleDaily() {
		// given
		LocalDate date = LocalDate.of(2026, 11, 1);
		OrderSalesInfo summary = OrderSalesInfo.of(10000L, 0L, 1L, 0L,
			List.of(OrderDailySalesInfo.of(date, 10000L, 0L, 1L)));
		given(orderService.findSalesSummary(date, date)).willReturn(summary);

		// when
		AdminDashboardResponse result = adminDashboardService.findDashboard(date, date);

		// then
		assertThat(result.getDaily()).hasSize(1);
		assertThat(result.getDaily().get(0).getDate()).isEqualTo(date);
		assertThat(result.getDaily().get(0).getSalesAmount()).isEqualTo(10000L);
	}

	@Test
	@DisplayName("시작일이 종료일보다 늦으면 예외가 발생한다")
	void findDashboard_fromAfterTo_throwsException() {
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
	@DisplayName("기간이 1년을 하루라도 넘으면 예외가 발생한다")
	void findDashboard_periodOverOneYear_throwsException() {
		// given
		LocalDate from = LocalDate.of(2025, 11, 1);
		LocalDate to = LocalDate.of(2026, 11, 2);

		// when & then
		assertThatThrownBy(() -> adminDashboardService.findDashboard(from, to))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode")
			.isEqualTo(ErrorCode.DASHBOARD_PERIOD_INVALID);
		then(orderService).shouldHaveNoInteractions();
	}

	@Test
	@DisplayName("기간이 정확히 1년이면 조회에 성공한다")
	void findDashboard_periodExactlyOneYear_succeeds() {
		// given
		LocalDate from = LocalDate.of(2026, 11, 1);
		LocalDate to = LocalDate.of(2027, 11, 1);
		given(orderService.findSalesSummary(from, to))
			.willReturn(OrderSalesInfo.of(0L, 0L, 0L, 0L, List.of()));

		// when
		AdminDashboardResponse result = adminDashboardService.findDashboard(from, to);

		// then
		assertThat(result.getDaily()).hasSize(366);
		assertThat(result.getDaily().get(0).getDate()).isEqualTo(from);
		assertThat(result.getDaily().get(365).getDate()).isEqualTo(to);
	}

	@Test
	@DisplayName("주문이 하나도 없으면 모든 날짜가 0으로 채워진다")
	void findDashboard_noOrders_allZero() {
		// given
		LocalDate from = LocalDate.of(2026, 11, 1);
		LocalDate to = LocalDate.of(2026, 11, 5);
		given(orderService.findSalesSummary(from, to))
			.willReturn(OrderSalesInfo.of(0L, 0L, 0L, 0L, List.of()));

		// when
		AdminDashboardResponse result = adminDashboardService.findDashboard(from, to);

		// then
		assertThat(result.getSalesAmount()).isZero();
		assertThat(result.getPaidAmount()).isZero();
		assertThat(result.getRefundAmount()).isZero();
		assertThat(result.getOrderCount()).isZero();
		assertThat(result.getRefundCount()).isZero();
		assertThat(result.getDaily()).hasSize(5);
		assertThat(result.getDaily()).extracting(AdminDailySalesResponse::getSalesAmount)
			.containsOnly(0L);
		assertThat(result.getDaily()).extracting(AdminDailySalesResponse::getOrderCount)
			.containsOnly(0L);
	}

	@Test
	@DisplayName("환불이 결제보다 크면 매출이 음수가 된다")
	void findDashboard_refundExceedsPaid_negativeSales() {
		// given
		LocalDate from = LocalDate.of(2026, 11, 1);
		LocalDate to = LocalDate.of(2026, 11, 1);
		OrderSalesInfo summary = OrderSalesInfo.of(0L, 5000L, 0L, 1L,
			List.of(OrderDailySalesInfo.of(from, 0L, 5000L, 0L)));
		given(orderService.findSalesSummary(from, to)).willReturn(summary);

		// when
		AdminDashboardResponse result = adminDashboardService.findDashboard(from, to);

		// then
		assertThat(result.getSalesAmount()).isEqualTo(-5000L);
		assertThat(result.getDaily().get(0).getSalesAmount()).isEqualTo(-5000L);
	}
}
