package com.kimleewontech.product.dto.response;

import com.kimleewontech.product.entity.Product;
import com.kimleewontech.product.enums.ProductStatus;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class ProductStatusUpdateResponse {

	// 속성
	private final Long productId; // 상품 ID
	private final ProductStatus status; // 변경된 상품 상태
	private final Integer stock; // 현재 재고 수량
	private final boolean soldOut; // 품절 여부

	// 기능 : 상품 엔티티를 상품 상태 변경 응답 DTO로 변환
	public static ProductStatusUpdateResponse from(Product product) {
		return new ProductStatusUpdateResponse(
			product.getId(),
			product.getStatus(),
			product.getStock(),
			// 재고 수량이 아닌 상품 상태를 기준으로 품절 여부 판단
			product.getStatus() == ProductStatus.SOLDOUT
		);
	}
}
