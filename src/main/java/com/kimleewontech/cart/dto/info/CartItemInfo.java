package com.kimleewontech.cart.dto.info;

import com.kimleewontech.cart.entity.CartItem;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class CartItemInfo {

	private final Long productId;
	private final int quantity;

	public static CartItemInfo from(CartItem cartItem) {
		return new CartItemInfo(cartItem.getProduct().getId(), cartItem.getQuantity());
	}
}
