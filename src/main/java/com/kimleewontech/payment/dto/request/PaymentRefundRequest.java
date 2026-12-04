package com.kimleewontech.payment.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class PaymentRefundRequest {

	// 환불할 주문 (필수)
	@NotNull(message = "환불할 주문을 선택해주세요.")
	private Long orderId;

	// 환불 사유 (선택, 255자 이하)
	@NotBlank(message = "환불 사유를 입력해주세요.")
	@Size(max = 255, message = "환불 사유는 255자 이하로 입력해주세요.")
	private String reason;
}
