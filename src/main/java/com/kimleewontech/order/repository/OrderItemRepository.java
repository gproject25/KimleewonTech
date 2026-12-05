package com.kimleewontech.order.repository;

import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.kimleewontech.order.entity.OrderItem;

public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {

	// 주문의 주문 항목 목록, 상품 ID 순 (재고 복구 시 락 순서를 통일해 데드락 방지)
	List<OrderItem> findAllByOrder_IdOrderByProduct_IdAsc(Long orderId);

	// 여러 주문의 주문 항목을 한 번에 조회 (목록 조회 N+1 방지), 상품 ID 순. 이미지 때문에 상품도 함께 가져온다.
	@EntityGraph(attributePaths = "product")
	List<OrderItem> findAllByOrder_IdInOrderByProduct_IdAsc(List<Long> orderIds);
}
