package com.kimleewontech.order.dto.info;

import com.kimleewontech.order.entity.OrderItem;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class OrderItemDetailedInfo {
	private final Long orderItemId;
	private final Long productId;
	private final String productName;
	private final Long price;
	private final Integer quantity;
	private final Long subtotal;

	public static OrderItemDetailedInfo from(OrderItem orderItem) {
		return new OrderItemDetailedInfo(
			orderItem.getId(),
			orderItem.getProduct().getId(),
			orderItem.getProductName(),
			orderItem.getUnitPrice(),
			orderItem.getQuantity(),
			orderItem.getUnitPrice() * orderItem.getQuantity()
		);
	}
}