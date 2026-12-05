package com.kimleewontech.payment.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.kimleewontech.payment.facade.PaymentFacade;

import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/payment")
public class WebhookController {

	private final PaymentFacade paymentFacade;

	@PostMapping("/webhooks")
	public ResponseEntity<Void> receiveWebhook(
		@RequestHeader(value = "webhook-id", required = false) String webhookId,
		@RequestHeader(value = "webhook-timestamp", required = false) String webhookTimestamp,
		@RequestHeader(value = "webhook-signature", required = false) String webhookSignature,
		@RequestBody(required = false) String body) {

		// 웹훅 처리 요청
		paymentFacade.processWebhook(webhookId, webhookTimestamp, webhookSignature, body);

		// 응답 본문 없이 200 OK 반환
		return ResponseEntity.ok().build();
	}
}
