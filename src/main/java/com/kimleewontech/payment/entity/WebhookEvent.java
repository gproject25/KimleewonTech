package com.kimleewontech.payment.entity;

import java.time.LocalDateTime;

import com.kimleewontech.common.entity.BaseEntity;
import com.kimleewontech.payment.enums.WebhookEventStatus;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "webhook_events")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class WebhookEvent extends BaseEntity {

	// 속성
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(length = 100, nullable = false, unique = true)
	private String webhookId; // 웹훅 고유 ID

	@Column(length = 50, nullable = false)
	private String eventType;

	@Column(length = 64)
	private String portonePaymentId; // portOne 결제 ID

	@Column(columnDefinition = "TEXT", nullable = false)
	private String payload;

	@Enumerated(EnumType.STRING)
	@Column(length = 20, nullable = false)
	private WebhookEventStatus status; // 웹훅 처리 결과 상태

	@Column(nullable = false)
	private LocalDateTime receivedAt; // 웹훅 수신 시각

	// 생성자
	@Builder(access = AccessLevel.PRIVATE)
	private WebhookEvent(String webhookId, String eventType, String portonePaymentId, String payload,
		WebhookEventStatus status, LocalDateTime receivedAt) {
		this.webhookId = webhookId;
		this.eventType = eventType;
		this.portonePaymentId = portonePaymentId;
		this.payload = payload;
		this.status = status;
		this.receivedAt = receivedAt;
	}

	// 기능 : 웹훅 이벤트 객체 생성
	public static WebhookEvent create(String webhookId, String eventType,
		String portonePaymentId, String payload, WebhookEventStatus status) {

		return WebhookEvent.builder()
			.webhookId(webhookId)
			.eventType(eventType)
			.portonePaymentId(portonePaymentId)
			.payload(payload)
			.status(status)
			// 웹훅 수신 시각 서버의 현재 시각으로 설정
			.receivedAt(LocalDateTime.now())
			.build();
	}
}