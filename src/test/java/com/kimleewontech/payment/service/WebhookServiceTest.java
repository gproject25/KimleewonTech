package com.kimleewontech.payment.service;

import static org.mockito.Mockito.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.kimleewontech.payment.gateway.PaymentGateway;
import com.kimleewontech.payment.gateway.WebhookVerifier;
import com.kimleewontech.payment.repository.WebhookEventRepository;

import tools.jackson.databind.ObjectMapper;

@ExtendWith(MockitoExtension.class)
class WebhookServiceTest {

	// 속성
	@Mock
	private WebhookVerifier webhookVerifier;

	@Mock
	private WebhookEventRepository webhookEventRepository;

	@Mock
	private ObjectMapper objectMapper;

	@Mock
	private PaymentService paymentService;

	@Mock
	private PaymentGateway paymentGateway;

	@InjectMocks
	private WebhookService webhookService;

	// 웹훅 서명 검증 실패 시 후속 처리 종료
	@Test
	void processWebhook_invalidSignature() {
		// given
		String webhookId = "webhook-test";
		String webhookTimestamp = "1234567890";
		String webhookSignature = "invalid-signature";
		String body = "{}";

		when(webhookVerifier.verify(
			webhookId, webhookTimestamp, webhookSignature, body))
			.thenReturn(false);

		// when
		webhookService.processWebhook(
			webhookId, webhookTimestamp, webhookSignature, body);

		// then
		verify(webhookVerifier).verify(
			webhookId, webhookTimestamp, webhookSignature, body);

		verifyNoInteractions(
			webhookEventRepository,
			objectMapper,
			paymentService,
			paymentGateway
		);
	}

	// 중복 웹훅 수신 시 후속 처리 종료
	@Test
	void processWebhook_duplicateWebhook() {
		// given
		String webhookId = "webhook-test";
		String webhookTimestamp = "1234567890";
		String webhookSignature = "valid-signature";
		String body = "{}";

		when(webhookVerifier.verify(
			webhookId, webhookTimestamp, webhookSignature, body))
			.thenReturn(true);

		when(webhookEventRepository.existsByWebhookId(webhookId))
			.thenReturn(true);

		// when
		webhookService.processWebhook(
			webhookId, webhookTimestamp, webhookSignature, body);

		// then
		verify(webhookVerifier).verify(
			webhookId, webhookTimestamp, webhookSignature, body);

		verify(webhookEventRepository).existsByWebhookId(webhookId);

		verifyNoMoreInteractions(webhookEventRepository);

		verifyNoInteractions(
			objectMapper,
			paymentService,
			paymentGateway
		);
	}
}