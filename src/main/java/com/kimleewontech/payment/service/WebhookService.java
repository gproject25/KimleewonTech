package com.kimleewontech.payment.service;

import org.springframework.stereotype.Service;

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

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Service
@Slf4j
@RequiredArgsConstructor
public class WebhookService {

	private final WebhookVerifier webhookVerifier; // 웹훅 서명 검증
	private final WebhookEventRepository webhookEventRepository; // 웹훅 이벤트 조회 및 저장
	private final ObjectMapper objectMapper; // 웹훅 JSON 데이터 변환
	private final PaymentService paymentService; // 결제 정보 조회 및 처리
	private final PaymentGateway paymentGateway; // 포트원 결제 정보 조회

	// 포트원 웹훅 수신 및 처리
	public WebhookProcessInfo processWebhook(String webhookId, String webhookTimestamp,
		String webhookSignature, String body) {

		// 웹훅 서명 검증
		boolean verified = webhookVerifier.verify(
			webhookId, webhookTimestamp, webhookSignature, body);

		// 서명 검증 실패 시 경고 로그 기록 및 처리 종료
		if (!verified) {
			log.warn("웹훅 서명 검증 실패: webhookId={}", webhookId);
			return null;
		}

		// 중복 웹훅 확인
		boolean duplicate = webhookEventRepository.existsByWebhookId(webhookId);

		// 중복 웹훅이면 로그 기록 및 처리 종료
		if (duplicate) {
			log.info("중복 웹훅 수신: webhookId={}", webhookId);
			return null;
		}

		// 웹훅 요청 본문 JSON 변환
		JsonNode root = objectMapper.readTree(body);

		// 웹훅 이벤트 종류 추출
		String eventType = root.path("type").asText();

		// 포트원 결제 ID 추출
		String portonePaymentId = root.path("data").path("paymentId").asText();

		// 웹훅 처리 대상 확인
		boolean supportedEvent = "Transaction.Paid".equals(eventType)
			|| "Transaction.Cancelled".equals(eventType);

		// 처리 대상이 아닌 웹훅 저장 및 처리 종료
		if (!supportedEvent) {
			WebhookEvent webhookEvent = WebhookEvent.create(
				webhookId, eventType, portonePaymentId, body, WebhookEventStatus.IGNORED);

			webhookEventRepository.save(webhookEvent);
			return null;
		}

		// 결제 정보 조회
		Payment payment;
		try {
			payment = paymentService.findPayment(portonePaymentId);
		} catch (BusinessException e) {
			// 존재하지 않는 결제 정보라면 IGNORED 처리
			if (e.getErrorCode() == ErrorCode.PAYMENT_NOT_FOUND) {
				WebhookEvent webhookEvent = WebhookEvent.create(
					webhookId, eventType, portonePaymentId, body, WebhookEventStatus.IGNORED);

				webhookEventRepository.save(webhookEvent);
				return null;
			}
			throw e;
		}

		// 포트원 결제 정보 재조회
		PaymentGatewayInfo paymentGatewayInfo = paymentGateway.getPayment(portonePaymentId);

		// 웹훅 처리에 필요한 정보 반환
		return new WebhookProcessInfo(
			eventType,
			portonePaymentId,
			payment,
			paymentGatewayInfo
		);
	}

	// 기능 : 처리 완료된 웹훅 이벤트 저장
	public void saveProcessedEvent(String webhookId, String eventType,
		String portonePaymentId, String body) {

		// 처리 완료 상태의 웹훅 이벤트 객체 생성
		WebhookEvent webhookEvent = WebhookEvent.create(
			webhookId,
			eventType,
			portonePaymentId,
			body,
			WebhookEventStatus.PROCESSED
		);

		// 웹훅 이벤트 DB 저장
		webhookEventRepository.save(webhookEvent);
	}
}
