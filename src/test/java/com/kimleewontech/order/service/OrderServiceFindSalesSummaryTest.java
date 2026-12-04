package com.kimleewontech.order.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.BDDMockito.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.kimleewontech.order.dto.info.OrderDailySalesInfo;
import com.kimleewontech.order.dto.info.OrderSalesInfo;
import com.kimleewontech.order.repository.OrderRepository;
import com.kimleewontech.order.repository.OrderRepository.DailySalesTotal;
import com.kimleewontech.order.repository.OrderRepository.SalesTotal;

@ExtendWith(MockitoExtension.class)
class OrderServiceFindSalesSummaryTest {

	private static final LocalDate FROM = LocalDate.of(2026, 11, 1);
	private static final LocalDate TO = LocalDate.of(2026, 11, 30);
	// 11/1 ~ 11/30 조회 → 11/1 00:00 이상, 12/1 00:00 미만 (11/30 하루 전체 포함)
	private static final LocalDateTime START = LocalDateTime.of(2026, 11, 1, 0, 0);
	private static final LocalDateTime END = LocalDateTime.of(2026, 12, 1, 0, 0);

	@Mock
	private OrderRepository orderRepository;

	@InjectMocks
	private OrderService orderService;

	@Test
	void 매출집계_날짜를_시각으로_바꿔서_조회하고_합계를_그대로_전달() {
		// given (가짜 결과를 먼저 만들고 설정)
		SalesTotal paid = total(50000L, 3L);
		SalesTotal refunded = total(8000L, 1L);
		given(orderRepository.sumPaid(START, END)).willReturn(paid);
		given(orderRepository.sumRefunded(START, END)).willReturn(refunded);
		given(orderRepository.sumPaidByDate(START, END)).willReturn(List.of());
		given(orderRepository.sumRefundedByDate(START, END)).willReturn(List.of());

		// when
		OrderSalesInfo result = orderService.findSalesSummary(FROM, TO);

		// then
		assertThat(result.getPaidAmount()).isEqualTo(50000L);
		assertThat(result.getRefundAmount()).isEqualTo(8000L);
		assertThat(result.getOrderCount()).isEqualTo(3L);
		assertThat(result.getRefundCount()).isEqualTo(1L);
		assertThat(result.getDaily()).isEmpty();
	}

	@Test
	void 매출집계_결제날과_환불날을_날짜순_한줄로_합침() {
		// given (11/5 결제만, 11/7 결제 + 환불, 11/9 환불만)
		LocalDate nov5 = LocalDate.of(2026, 11, 5);
		LocalDate nov7 = LocalDate.of(2026, 11, 7);
		LocalDate nov9 = LocalDate.of(2026, 11, 9);
		SalesTotal paid = total(40000L, 3L);
		SalesTotal refunded = total(13000L, 2L);
		List<DailySalesTotal> paidByDate = List.of(daily(nov5, 30000L, 2L), daily(nov7, 10000L, 1L));
		List<DailySalesTotal> refundedByDate = List.of(daily(nov7, 5000L, 1L), daily(nov9, 8000L, 1L));

		given(orderRepository.sumPaid(START, END)).willReturn(paid);
		given(orderRepository.sumRefunded(START, END)).willReturn(refunded);
		given(orderRepository.sumPaidByDate(START, END)).willReturn(paidByDate);
		given(orderRepository.sumRefundedByDate(START, END)).willReturn(refundedByDate);

		// when
		List<OrderDailySalesInfo> result = orderService.findSalesSummary(FROM, TO).getDaily();

		// then (3줄, 날짜 순)
		assertThat(result).extracting(OrderDailySalesInfo::getDate).containsExactly(nov5, nov7, nov9);

		assertThat(result.get(0).getPaidAmount()).isEqualTo(30000L);
		assertThat(result.get(0).getRefundAmount()).isZero();
		assertThat(result.get(0).getOrderCount()).isEqualTo(2L);

		assertThat(result.get(1).getPaidAmount()).isEqualTo(10000L);
		assertThat(result.get(1).getRefundAmount()).isEqualTo(5000L);
		assertThat(result.get(1).getOrderCount()).isEqualTo(1L);

		assertThat(result.get(2).getPaidAmount()).isZero();
		assertThat(result.get(2).getRefundAmount()).isEqualTo(8000L);
		assertThat(result.get(2).getOrderCount()).isZero();
	}

	// 가짜 쿼리 결과: 기간 합계 (금액, 건수)
	private SalesTotal total(Long amount, Long count) {
		SalesTotal total = mock(SalesTotal.class);
		given(total.getTotalAmount()).willReturn(amount);
		given(total.getOrderCount()).willReturn(count);
		return total;
	}

	// 가짜 쿼리 결과: 하루치 합계 (날짜, 금액, 건수)
	private DailySalesTotal daily(LocalDate date, Long amount, Long count) {
		DailySalesTotal daily = mock(DailySalesTotal.class);
		given(daily.getSalesDate()).willReturn(date);
		given(daily.getTotalAmount()).willReturn(amount);
		lenient().when(daily.getOrderCount()).thenReturn(count);
		return daily;
	}
}