package com.kimleewontech.payment.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class PaymentConfirmRequest {

	@NotNull(message = "주문 ID는 필수입니다.")
	private Long orderId;

	@NotBlank(message = "결제 번호는 필수입니다.")
	private String portonePaymentId;
}