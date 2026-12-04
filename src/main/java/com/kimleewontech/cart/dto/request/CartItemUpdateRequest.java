package com.kimleewontech.cart.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;

// 요청 본문
// @Valid 로 검증 (실패하면 400)
@Getter
@NoArgsConstructor
public class CartItemUpdateRequest {

	// 바꿀 수량 (필수, 1이상)
	@NotNull(message = "수량은 필수입니다.")
	@Min(value = 1, message = "수량은 1 이상이어야 합니다.")
	private Integer quantity;
}
