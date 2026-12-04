package com.kimleewontech.product.dto.response;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import com.kimleewontech.product.entity.Product;
import com.kimleewontech.product.enums.ProductStatus;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@JsonPropertyOrder({"productId", "name", "price", "stock", "description", "imageUrl", "soldOut"})
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class ProductCustomerDetailResponse {

	private final Long productId;
	private final String name;
	private final Long price;
	private final Integer stock;
	private final String description;
	private final String imageUrl;
	private final boolean soldOut;

	public static ProductCustomerDetailResponse from(Product product) {
		return new ProductCustomerDetailResponse(
			product.getId(),
			product.getName(),
			product.getPrice(),
			product.getStock(),
			product.getDescription(),
			product.getImageUrl(),
			product.getStatus() == ProductStatus.SOLDOUT
		);
	}
}