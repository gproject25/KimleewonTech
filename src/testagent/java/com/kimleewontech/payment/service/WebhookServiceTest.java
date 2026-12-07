package com.kimleewontech.payment.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.*;

import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.kimleewontech.common.exception.BusinessException;
import com.kimleewontech.common.exception.ErrorCode;
import com.kimleewontech.payment.dto.info.PaymentGatewayInfo;
import com.kimleewontech.payment.dto.info.WebhookProcessInfo;
import com.kimleewontech.payment.entity.Payment;
import com.kimleewontech.payment.entity.WebhookEvent;
import com.kimleewontech.payment.enums.WebhookEventStatus;
import com.kimleewontech.payment.gateway.PaymentGateway;
import com.kimleewontech.payment.gateway.WebhookVerifier;
import com.kimleewontech.payment.repository.WebhookEventRepository;

import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

@ExtendWith(MockitoExtension.class)
class WebhookServiceTest {

	private static final String WEBHOOK_ID = "webhook-1";
	private static final String TIMESTAMP = "1234567890";
	private static final String SIGNATURE = "signature";
	private static final String PORTONE_PAYMENT_ID = "payment-abc";

	@Mock
	private WebhookVerifier webhookVerifier;

	@Mock
	private WebhookEventRepository webhookEventRepository;

	@Mock
	private PaymentService paymentService;

	@Mock
	private PaymentGateway paymentGateway;

	private final ObjectMapper objectMapper = JsonMapper.builder().build();

	private WebhookService webhookService;

	@BeforeEach
	void setUp() {
		webhookService = new WebhookService(
			webhookVerifier, webhookEventRepository, objectMapper, paymentService, paymentGateway);
	}

	private String body(String type) {
		return "{\"type\":\"" + type + "\",\"data\":{\"paymentId\":\"" + PORTONE_PAYMENT_ID + "\"}}";
	}

	@Test
	@DisplayName("서명이 유효하고 신규 Transaction.Paid 웹훅이며 결제 정보가 있으면 처리 정보를 반환한다")
	void processWebhook_validPaidEvent_returnsProcessInfo() {
		// given
		String body = body("Transaction.Paid");
		Payment payment = mock(Payment.class);
		PaymentGatewayInfo gatewayInfo = PaymentGatewayInfo.of(
			PORTONE_PAYMENT_ID, "PAID", 1000L, "CARD", LocalDateTime.of(2026, 1, 1, 0, 0));
		given(webhookVerifier.verify(WEBHOOK_ID, TIMESTAMP, SIGNATURE, body)).willReturn(true);
		given(webhookEventRepository.existsByWebhookId(WEBHOOK_ID)).willReturn(false);
		given(paymentService.findPayment(PORTONE_PAYMENT_ID)).willReturn(payment);
		given(paymentGateway.getPayment(PORTONE_PAYMENT_ID)).willReturn(gatewayInfo);

		// when
		WebhookProcessInfo result = webhookService.processWebhook(WEBHOOK_ID, TIMESTAMP, SIGNATURE, body);

		// then
		assertThat(result).isNotNull();
		assertThat(result.getEventType()).isEqualTo("Transaction.Paid");
		assertThat(result.getPortonePaymentId()).isEqualTo(PORTONE_PAYMENT_ID);
		assertThat(result.getPayment()).isSameAs(payment);
		assertThat(result.getPaymentGatewayInfo()).isSameAs(gatewayInfo);
		then(webhookEventRepository).should(never()).save(any(WebhookEvent.class));
	}

	@Test
	@DisplayName("Transaction.Cancelled 웹훅도 처리 정보를 반환한다")
	void processWebhook_cancelledEvent_returnsProcessInfo() {
		// given
		String body = body("Transaction.Cancelled");
		Payment payment = mock(Payment.class);
		PaymentGatewayInfo gatewayInfo = PaymentGatewayInfo.of(
			PORTONE_PAYMENT_ID, "CANCELLED", 1000L, "CARD", null);
		given(webhookVerifier.verify(WEBHOOK_ID, TIMESTAMP, SIGNATURE, body)).willReturn(true);
		given(webhookEventRepository.existsByWebhookId(WEBHOOK_ID)).willReturn(false);
		given(paymentService.findPayment(PORTONE_PAYMENT_ID)).willReturn(payment);
		given(paymentGateway.getPayment(PORTONE_PAYMENT_ID)).willReturn(gatewayInfo);

		// when
		WebhookProcessInfo result = webhookService.processWebhook(WEBHOOK_ID, TIMESTAMP, SIGNATURE, body);

		// then
		assertThat(result).isNotNull();
		assertThat(result.getEventType()).isEqualTo("Transaction.Cancelled");
		assertThat(result.getPaymentGatewayInfo()).isSameAs(gatewayInfo);
		then(paymentGateway).should().getPayment(PORTONE_PAYMENT_ID);
	}

	@Test
	@DisplayName("서명 검증에 실패하면 저장 없이 null 을 반환한다")
	void processWebhook_invalidSignature_returnsNull() {
		// given
		String body = body("Transaction.Paid");
		given(webhookVerifier.verify(WEBHOOK_ID, TIMESTAMP, SIGNATURE, body)).willReturn(false);

		// when
		WebhookProcessInfo result = webhookService.processWebhook(WEBHOOK_ID, TIMESTAMP, SIGNATURE, body);

		// then
		assertThat(result).isNull();
		then(webhookEventRepository).should(never()).existsByWebhookId(anyString());
		then(webhookEventRepository).should(never()).save(any(WebhookEvent.class));
		then(paymentService).should(never()).findPayment(anyString());
	}

	@Test
	@DisplayName("이미 수신한 웹훅이면 저장 없이 null 을 반환한다")
	void processWebhook_duplicateWebhook_returnsNull() {
		// given
		String body = body("Transaction.Paid");
		given(webhookVerifier.verify(WEBHOOK_ID, TIMESTAMP, SIGNATURE, body)).willReturn(true);
		given(webhookEventRepository.existsByWebhookId(WEBHOOK_ID)).willReturn(true);

		// when
		WebhookProcessInfo result = webhookService.processWebhook(WEBHOOK_ID, TIMESTAMP, SIGNATURE, body);

		// then
		assertThat(result).isNull();
		then(webhookEventRepository).should(never()).save(any(WebhookEvent.class));
		then(paymentService).should(never()).findPayment(anyString());
	}

	@Test
	@DisplayName("처리 대상이 아닌 이벤트 타입이면 IGNORED 로 저장하고 null 을 반환한다")
	void processWebhook_unsupportedEventType_savesIgnoredAndReturnsNull() {
		// given
		String body = body("Transaction.Ready");
		given(webhookVerifier.verify(WEBHOOK_ID, TIMESTAMP, SIGNATURE, body)).willReturn(true);
		given(webhookEventRepository.existsByWebhookId(WEBHOOK_ID)).willReturn(false);

		// when
		WebhookProcessInfo result = webhookService.processWebhook(WEBHOOK_ID, TIMESTAMP, SIGNATURE, body);

		// then
		assertThat(result).isNull();
		ArgumentCaptor<WebhookEvent> captor = ArgumentCaptor.forClass(WebhookEvent.class);
		then(webhookEventRepository).should().save(captor.capture());
		assertThat(captor.getValue().getStatus()).isEqualTo(WebhookEventStatus.IGNORED);
		assertThat(captor.getValue().getWebhookId()).isEqualTo(WEBHOOK_ID);
		assertThat(captor.getValue().getEventType()).isEqualTo("Transaction.Ready");
		then(paymentService).should(never()).findPayment(anyString());
	}

	@Test
	@DisplayName("결제 정보가 없으면(PAYMENT_NOT_FOUND) IGNORED 로 저장하고 null 을 반환한다")
	void processWebhook_paymentNotFound_savesIgnoredAndReturnsNull() {
		// given
		String body = body("Transaction.Paid");
		given(webhookVerifier.verify(WEBHOOK_ID, TIMESTAMP, SIGNATURE, body)).willReturn(true);
		given(webhookEventRepository.existsByWebhookId(WEBHOOK_ID)).willReturn(false);
		given(paymentService.findPayment(PORTONE_PAYMENT_ID))
			.willThrow(new BusinessException(ErrorCode.PAYMENT_NOT_FOUND));

		// when
		WebhookProcessInfo result = webhookService.processWebhook(WEBHOOK_ID, TIMESTAMP, SIGNATURE, body);

		// then
		assertThat(result).isNull();
		ArgumentCaptor<WebhookEvent> captor = ArgumentCaptor.forClass(WebhookEvent.class);
		then(webhookEventRepository).should().save(captor.capture());
		assertThat(captor.getValue().getStatus()).isEqualTo(WebhookEventStatus.IGNORED);
		assertThat(captor.getValue().getPortonePaymentId()).isEqualTo(PORTONE_PAYMENT_ID);
		then(paymentGateway).should(never()).getPayment(anyString());
	}

	@Test
	@DisplayName("결제 조회 중 PAYMENT_NOT_FOUND 가 아닌 BusinessException 이 발생하면 그대로 던진다")
	void processWebhook_otherBusinessException_throwsException() {
		// given
		String body = body("Transaction.Paid");
		given(webhookVerifier.verify(WEBHOOK_ID, TIMESTAMP, SIGNATURE, body)).willReturn(true);
		given(webhookEventRepository.existsByWebhookId(WEBHOOK_ID)).willReturn(false);
		given(paymentService.findPayment(PORTONE_PAYMENT_ID))
			.willThrow(new BusinessException(ErrorCode.INTERNAL_ERROR));

		// when & then
		assertThatThrownBy(() -> webhookService.processWebhook(WEBHOOK_ID, TIMESTAMP, SIGNATURE, body))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode").isEqualTo(ErrorCode.INTERNAL_ERROR);
		then(webhookEventRepository).should(never()).save(any(WebhookEvent.class));
	}

	@Test
	@DisplayName("body 에 type 이나 data.paymentId 가 없으면 이벤트 타입 누락으로 IGNORED 로 저장하고 null 을 반환한다")
	void processWebhook_missingRequiredFields_savesIgnoredAndReturnsNull() {
		// given
		String body = "{}";
		given(webhookVerifier.verify(WEBHOOK_ID, TIMESTAMP, SIGNATURE, body)).willReturn(true);
		given(webhookEventRepository.existsByWebhookId(WEBHOOK_ID)).willReturn(false);

		// when
		WebhookProcessInfo result = webhookService.processWebhook(WEBHOOK_ID, TIMESTAMP, SIGNATURE, body);

		// then
		assertThat(result).isNull();
		ArgumentCaptor<WebhookEvent> captor = ArgumentCaptor.forClass(WebhookEvent.class);
		then(webhookEventRepository).should().save(captor.capture());
		assertThat(captor.getValue().getStatus()).isEqualTo(WebhookEventStatus.IGNORED);
		assertThat(captor.getValue().getEventType()).isEmpty();
		then(paymentService).should(never()).findPayment(anyString());
	}
}
