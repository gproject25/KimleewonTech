package com.kimleewontech.order.dto.response;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.kimleewontech.order.entity.Order;
import com.kimleewontech.order.entity.OrderItem;
import com.kimleewontech.order.enums.OrderStatus;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class OrderSummaryResponse {

	private Long orderId;

	private String orderNumber;

	private OrderStatus status;

	private Long totalAmount;

	private List<OrderItemResponse> orderItems; // 주문 상품 전체 (주문 당시 이름 · 단가, 수량)

	private LocalDateTime createdAt;

	// orderItems는 상품 ID 순 (상세 조회와 같은 순서)
	public static OrderSummaryResponse from(Order order, List<OrderItem> orderItems) {
		List<OrderItemResponse> orderItemResponses = new ArrayList<>();
		for (OrderItem orderItem : orderItems) {
			orderItemResponses.add(OrderItemResponse.from(orderItem));
		}

		return new OrderSummaryResponse(
			order.getId(),
			order.getOrderNumber(),
			order.getStatus(),
			order.getTotalAmount(),
			orderItemResponses,
			order.getCreatedAt()
		);
	}
}
