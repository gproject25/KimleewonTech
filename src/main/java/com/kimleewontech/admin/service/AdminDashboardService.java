package com.kimleewontech.admin.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kimleewontech.admin.dto.response.AdminDailySalesResponse;
import com.kimleewontech.admin.dto.response.AdminDashboardResponse;
import com.kimleewontech.common.exception.BusinessException;
import com.kimleewontech.common.exception.ErrorCode;
import com.kimleewontech.order.dto.info.OrderDailySalesInfo;
import com.kimleewontech.order.dto.info.OrderSalesInfo;
import com.kimleewontech.order.service.OrderService;

import lombok.RequiredArgsConstructor;

// 관리자 매출 대시보드 (주문 도메인을 부르는 복합 서비스, 컨트롤러만 호출)
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminDashboardService {

	private final OrderService orderService;

	// 기간 매출 합계와 하루씩 매출을 조회합니다.
	public AdminDashboardResponse findDashboard(LocalDate from, LocalDate to) {
		// 1. 기간 검증
		validatePeriod(from, to);

		// 2. 주문 도메인에서 집계 받기 (주문이 있는 날만 옴)
		OrderSalesInfo summary = orderService.findSalesSummary(from, to);

		// 3. 날짜로 바로 찾을 수 있게 Map으로 바꾸기
		Map<LocalDate, OrderDailySalesInfo> dailyByDate = new HashMap<>();
		for (OrderDailySalesInfo dailySales : summary.getDaily()) {
			dailyByDate.put(dailySales.getDate(), dailySales);
		}

		// 4. from부터 to까지 하루씩 채우기 (주문 없는 날은 0)
		List<AdminDailySalesResponse> daily = new ArrayList<>();
		for (LocalDate date = from; !date.isAfter(to); date = date.plusDays(1)) {
			OrderDailySalesInfo dailySales = dailyByDate.get(date);
			if (dailySales == null) {
				daily.add(AdminDailySalesResponse.of(date, 0, 0, 0));
			} else {
				daily.add(AdminDailySalesResponse.of(date, dailySales.getPaidAmount(),
					dailySales.getRefundAmount(), dailySales.getOrderCount()));
			}
		}

		// 5. 응답 만들기 (매출 = 결제 − 환불은 DTO의 of에서 계산)
		return AdminDashboardResponse.of(from, to, summary.getPaidAmount(), summary.getRefundAmount(),
			summary.getOrderCount(), summary.getRefundCount(), daily);
	}

	// 시작일이 종료일보다 늦거나, 1년을 넘으면 DASHBOARD_PERIOD_INVALID
	private void validatePeriod(LocalDate from, LocalDate to) {
		if (from.isAfter(to) || to.isAfter(from.plusYears(1))) {
			throw new BusinessException(ErrorCode.DASHBOARD_PERIOD_INVALID);
		}
	}
}