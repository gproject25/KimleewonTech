package com.kimleewontech.order.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.*;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.kimleewontech.common.exception.BusinessException;
import com.kimleewontech.common.exception.ErrorCode;
import com.kimleewontech.common.response.PageResponse;
import com.kimleewontech.common.security.auth.AuthMember;
import com.kimleewontech.order.dto.request.OrderSearchRequest;
import com.kimleewontech.order.dto.response.OrderSummaryResponse;
import com.kimleewontech.order.enums.OrderPeriod;
import com.kimleewontech.order.repository.OrderItemRepository;
import com.kimleewontech.order.repository.OrderRepository;

@ExtendWith(MockitoExtension.class)
class OrderServiceFindOrderListTest {

	@Mock
	private OrderRepository orderRepository;

	@Mock
	private OrderItemRepository orderItemRepository;

	@InjectMocks
	private OrderService orderService;

	private final AuthMember member = mock(AuthMember.class);
	private final LocalDate today = LocalDate.now(ZoneId.of("Asia/Seoul"));

	private OrderSearchRequest request(OrderPeriod period, LocalDate startDate, LocalDate endDate) {
		return new OrderSearchRequest(null, null, period, startDate, endDate, null, null, null);
	}

	private void assertPeriodInvalid(OrderSearchRequest request) {
		assertThatThrownBy(() -> orderService.findOrderList(request, member))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode").isEqualTo(ErrorCode.ORDER_PERIOD_INVALID);
	}

	@Test
	void period와_직접설정_기간을_같이_보내면_예외() {
		assertPeriodInvalid(request(OrderPeriod.ONE_MONTH, today.minusDays(7), today));
	}

	@Test
	void 시작일만_있으면_예외() {
		assertPeriodInvalid(request(null, today.minusDays(7), null));
	}

	@Test
	void 시작일이_종료일보다_늦으면_예외() {
		assertPeriodInvalid(request(null, today, today.minusDays(1)));
	}

	@Test
	void 시작일이_5년_전보다_이전이면_예외() {
		assertPeriodInvalid(request(null, today.minusYears(5).minusDays(1), today));
	}

	@Test
	void 시작일이_정확히_5년_전이면_조회() {
		given(orderRepository.findOrderList(any(), any(), any(), any(), any(), any(Pageable.class)))
			.willReturn(Page.empty());
		given(orderItemRepository.findAllByOrder_IdInOrderByProduct_IdAsc(any())).willReturn(List.of());

		PageResponse<OrderSummaryResponse> response = orderService.findOrderList(
			request(null, today.minusYears(5), today), member);

		assertThat(response.getContent()).isEmpty();
		assertThat(response.getCurrentPage()).isEqualTo(1);
		assertThat(response.getTotalElements()).isZero();
	}

	@Test
	void 검색어_와일드카드는_이스케이프하고_종료일_다음날_0시를_끝으로_조회() {
		given(orderRepository.findOrderList(any(), any(), any(), any(), any(), any(Pageable.class)))
			.willReturn(Page.empty());
		given(orderItemRepository.findAllByOrder_IdInOrderByProduct_IdAsc(any())).willReturn(List.of());
		LocalDate startDate = today.minusDays(7);
		OrderSearchRequest request = new OrderSearchRequest(" 50%_할인 ", null, null, startDate, today, null, 2, 20);

		orderService.findOrderList(request, member);

		then(orderRepository).should().findOrderList(any(), eq("50\\%\\_할인"), isNull(),
			eq(startDate.atStartOfDay().minusHours(9)), eq(today.plusDays(1).atStartOfDay().minusHours(9)),
			argThat((Pageable p) -> p.getPageNumber() == 1 && p.getPageSize() == 20));
	}
}
