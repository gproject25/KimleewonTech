package com.kimleewontech.product.dto.request;

import com.kimleewontech.product.enums.ProductStatus;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class ProductStatusUpdateRequest {

	// 속성
	@NotNull(message = "상품 상태는 필수입니다.")
	private ProductStatus status;
}
