package com.kimleewontech.product.dto.response;

import com.kimleewontech.product.entity.Product;
import com.kimleewontech.product.enums.ProductStatus;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class ProductCreateResponse {

	// 속성
	private final Long productId;
	private final String name;
	private final Long price;
	private final Integer stock;
	private final ProductStatus status;
	private final Long adminId;

	// 기능 : 상품 엔티티를 상품 등록 응답 DTO로 변환
	public static ProductCreateResponse from(Product product) {
		return new ProductCreateResponse(
			product.getId(),
			product.getName(),
			product.getPrice(),
			product.getStock(),
			product.getStatus(),
			product.getAdmin().getId()
		);
	}
}
