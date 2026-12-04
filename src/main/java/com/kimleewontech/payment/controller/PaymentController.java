package com.kimleewontech.payment.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.kimleewontech.common.response.ApiResponse;
import com.kimleewontech.common.security.auth.AuthMember;
import com.kimleewontech.payment.dto.request.PaymentConfirmRequest;
import com.kimleewontech.payment.dto.request.PaymentRefundRequest;
import com.kimleewontech.payment.dto.response.PaymentConfirmResponse;
import com.kimleewontech.payment.dto.response.PaymentRefundResponse;
import com.kimleewontech.payment.facade.PaymentFacade;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/customer/payments")
@RequiredArgsConstructor
public class PaymentController {
	// 속성
	private final PaymentFacade paymentFacade;

	// 기능
	// 1. 결제 완료 확인
	@PostMapping("/confirm")
	public ResponseEntity<ApiResponse<PaymentConfirmResponse>> confirmPayment(
		@AuthenticationPrincipal AuthMember authMember,
		@Valid @RequestBody PaymentConfirmRequest request
	) {
		// 1. 서비스 처리
		PaymentConfirmResponse response = paymentFacade.confirmPayment(
			authMember.getMemberId(), request.getOrderId(), request.getPortonePaymentId()
		);

		// 2. 반환
		return ResponseEntity.status(HttpStatus.OK).body(ApiResponse.ok(response, HttpStatus.OK));
	}

	// 환불 API
	@PostMapping("/refunds")
	public ResponseEntity<ApiResponse<PaymentRefundResponse>> refund(
		@AuthenticationPrincipal AuthMember member,
		@Valid @RequestBody PaymentRefundRequest request
	) {
		PaymentRefundResponse response = paymentFacade.refund(member.getMemberId(), request);
		return ResponseEntity.status(HttpStatus.OK).body(ApiResponse.ok(response, HttpStatus.OK));
	}

}
