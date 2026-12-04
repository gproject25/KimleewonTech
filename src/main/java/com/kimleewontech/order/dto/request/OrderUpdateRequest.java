package com.kimleewontech.order.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class OrderUpdateRequest {

	@NotBlank(message = "배송지를 입력해주세요.")
	@Size(max = 255, message = "배송지는 255자 이하로 입력해주세요.")
	private String shippingAddress;
}
