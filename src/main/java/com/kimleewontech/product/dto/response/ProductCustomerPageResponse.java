package com.kimleewontech.product.dto.response;

import lombok.Getter;

// 고객 상품 목록 조회 응답 한 줄 (JPQL DTO 프로젝션으로 바로 생성)
@Getter
public class ProductCustomerPageResponse {

	private final Long productId;
	private final String name;
	private final Long price;
	private final String imageUrl;
	private final boolean soldOut;

	public ProductCustomerPageResponse(Long productId, String name, Long price, String imageUrl, Boolean soldOut) {
		this.productId = productId;
		this.name = name;
		this.price = price;
		this.imageUrl = imageUrl;
		this.soldOut = soldOut;
	}
}
