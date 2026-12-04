package com.kimleewontech.order.dto.response;

import com.kimleewontech.order.entity.OrderItem;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class OrderItemResponse {

	private Long productId;

	private String productName;

	private Integer quantity;

	private Long unitPrice;

	public static OrderItemResponse from(OrderItem orderItem) {
		return new OrderItemResponse(
			orderItem.getProduct().getId(),
			orderItem.getProductName(),
			orderItem.getQuantity(),
			orderItem.getUnitPrice()
		);
	}
}
