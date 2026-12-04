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
public class OrderDetailResponse {

	private Long orderId;

	private String orderNumber;

	private OrderStatus status;

	private Long totalAmount;

	private String shippingAddress;

	private List<OrderItemResponse> orderItems;

	private Boolean refundable;

	private Boolean cancellable;

	private Boolean addressEditable;

	private LocalDateTime createdAt;

	private LocalDateTime paidAt;

	private LocalDateTime refundedAt;

	private LocalDateTime cancelledAt;

	public static OrderDetailResponse from(Order order, List<OrderItem> orderItems) {
		OrderStatus status = order.getStatus();

		// 주문 상품 엔티티 목록 -> 응답 DTO 목록
		List<OrderItemResponse> orderItemResponses = new ArrayList<>();
		for (OrderItem orderItem : orderItems) {
			orderItemResponses.add(OrderItemResponse.from(orderItem));
		}

		return new OrderDetailResponse(
			order.getId(),
			order.getOrderNumber(),
			status,
			order.getTotalAmount(),
			order.getShippingAddress(),
			orderItemResponses,
			// 버튼 표시 규칙은 Order에서 관리 (취소 · 환불 · 배송지 변경 API 검증과 같은 규칙)
			order.isRefundable(),
			order.isCancellable(),
			order.isAddressEditable(),
			order.getCreatedAt(),
			order.getPaidAt(),
			order.getRefundedAt(),
			order.getCancelledAt()
		);
	}
}
