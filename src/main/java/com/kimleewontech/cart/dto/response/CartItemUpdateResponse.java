package com.kimleewontech.cart.dto.response;

import com.kimleewontech.cart.entity.CartItem;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

// 요청 응답
// 흐름: 수량이 바뀐 CartItem -> from()으로 변환 -> { "cartItemId": 10, "quantity": 3 }
@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class CartItemUpdateResponse {

	private final Long cartItemId;
	// 변경된 수량
	private final int quantity;

	// 엔티티 -> 응답 DTO 변환
	public static CartItemUpdateResponse from(CartItem cartItem) {
		return new CartItemUpdateResponse(
			cartItem.getId(),
			cartItem.getQuantity()
		);
	}
}
