package com.kimleewontech.order.scheduler;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.kimleewontech.order.repository.OrderRepository;
import com.kimleewontech.order.service.OrderService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

// 결제하지 않고 방치된 결제대기 주문을 주기적으로 만료(EXPIRED) 처리하고 재고를 복구
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderExpirationScheduler {

	// 결제대기 주문을 유지하는 시간 (팀에서 확정 필요, 로컬 테스트 시 1로 줄여서 확인)
	private static final long PAYMENT_TIMEOUT_MINUTES = 30;

	private final OrderRepository orderRepository;
	private final OrderService orderService;

	// 이전 실행이 끝나고 1분 뒤 다시 실행 (실행이 겹치지 않도록 fixedDelay 사용)
	@Scheduled(fixedDelay = 60_000)
	public void cancelExpiredPendingOrders() {
		LocalDateTime expiredBefore = LocalDateTime.now().minusMinutes(PAYMENT_TIMEOUT_MINUTES);
		List<Long> orderIds = orderRepository.findExpiredPendingOrderIds(expiredBefore);

		for (Long orderId : orderIds) {
			try {
				// 주문마다 따로 트랜잭션 (한 건이 실패해도 나머지는 롤백되지 않음)
				orderService.cancelPendingOrder(orderId);
			} catch (Exception e) {
				log.error("결제대기 주문 만료 처리 실패 orderId={}", orderId, e);
			}
		}
	}
}
