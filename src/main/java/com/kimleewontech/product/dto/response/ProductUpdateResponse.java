package com.kimleewontech.product.dto.response;

import com.kimleewontech.product.entity.Product;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class ProductUpdateResponse {

	// 속성
	private final Long productId;
	private final String name;
	private final Long price;

	// 기능 : 상품 엔티티를 상품 수정 응답 DTO로 변환
	public static ProductUpdateResponse from(Product product) {
		return new ProductUpdateResponse(
			product.getId(),
			product.getName(),
			product.getPrice()
		);
	}
}
