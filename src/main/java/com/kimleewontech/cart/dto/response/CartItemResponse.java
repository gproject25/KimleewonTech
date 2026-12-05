package com.kimleewontech.cart.dto.response;

import com.kimleewontech.cart.entity.CartItem;
import com.kimleewontech.product.entity.Product;
import com.kimleewontech.product.enums.ProductStatus;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

// GET /api/customer/carts/me 응답의 cartItems[] 한 줄
@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class CartItemResponse {

	private final Long cartItemId;
	private final Long productId;
	private final String productName;
	// 현재 판매가
	private final long price;
	private final int quantity;
	// price x quantity
	private final long subtotal;
	// 품절이면 true (JSON 이름: soldOut)
	private final boolean soldOut;

	// 상품 대표 이미지 URL
	private final String imageUrl;

	// 엔티티 -> 응답 DTO 변환
	public static CartItemResponse from(CartItem cartItem) {
		Product product = cartItem.getProduct();

		long subtotal = (long)product.getPrice() * cartItem.getQuantity();
		// 품절: SOLDOUT이거나 재고 0 (담기와 같은 기준)
		boolean soldOut = product.getStatus() == ProductStatus.SOLDOUT || product.getStock() <= 0;

		return new CartItemResponse(
			cartItem.getId(),
			product.getId(),
			product.getName(),
			product.getPrice(),
			cartItem.getQuantity(),
			subtotal,
			soldOut,
			product.getImageUrl()
		);
	}
}
