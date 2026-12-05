package com.kimleewontech.payment.gateway;

import org.springframework.stereotype.Component;

import com.kimleewontech.payment.config.PortOneProperties;

import io.portone.sdk.server.errors.WebhookVerificationException;
import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class WebhookVerifier {
	private final PortOneProperties portOneProperties;

	public boolean verify(String webhookId, String webhookTimestamp,
		String webhookSignature, String body) {

		// 웹훅 고유 ID 누락 및 공백 검증
		if (webhookId == null || webhookId.isBlank()) {
			return false;
		}

		// 웹훅 요청 본문 누락 및 공백 검증
		if (body == null || body.isBlank()) {
			return false;
		}

		// 웹훅 시크릿 가져오기
		String webhookSecret = portOneProperties.getWebhookSecret();

		// 웹훅 검증 객체 생성
		io.portone.sdk.server.webhook.WebhookVerifier verifier =
			new io.portone.sdk.server.webhook.WebhookVerifier(webhookSecret);

		// 웹훅 서명 검증
		try {
			verifier.verify(body, webhookId, webhookSignature, webhookTimestamp);
			return true;
		} catch (WebhookVerificationException e) {
			return false;
		}
	}
}
