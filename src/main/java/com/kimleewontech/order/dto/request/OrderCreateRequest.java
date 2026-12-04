package com.kimleewontech.order.dto.request;

import java.util.HashSet;
import java.util.List;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class OrderCreateRequest {

	@NotEmpty(message = "주문할 장바구니 항목을 1개 이상 선택해주세요.")
	@Size(max = 100, message = "한 번에 주문할 수 있는 장바구니 항목은 100개 이하입니다.")
	private List<@NotNull(message = "장바구니 항목 ID는 null일 수 없습니다.") Long> cartItemIds;

	@NotBlank(message = "배송지를 입력해주세요.")
	@Size(max = 255, message = "배송지는 255자 이하로 입력해주세요.")
	private String shippingAddress;

	@AssertTrue(message = "같은 장바구니 항목이 중복으로 들어왔습니다.")
	public boolean isCartItemIdsUnique() {
		return cartItemIds == null || new HashSet<>(cartItemIds).size() == cartItemIds.size();
	}
}
