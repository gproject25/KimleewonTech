package com.kimleewontech.payment.gateway;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;

import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.kimleewontech.common.exception.BusinessException;
import com.kimleewontech.common.exception.ErrorCode;
import com.kimleewontech.payment.config.PortOneProperties;
import com.kimleewontech.payment.dto.info.PaymentGatewayInfo;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
public class PortOneClient implements PaymentGateway {

	private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");
	private static final String METHOD_PREFIX = "PaymentMethod";

	private final RestClient portOneRestClient;
	private final PortOneProperties portOneProperties;

	@Override
	public PaymentGatewayInfo getPayment(String portonePaymentId) {
		PortOnePaymentResponse response;
		try {
			response = portOneRestClient.get()
				.uri(uriBuilder -> uriBuilder
					.path("/payments/{paymentId}")
					.queryParam("storeId", portOneProperties.getStoreId())
					.build(portonePaymentId))
				.retrieve()
				.body(PortOnePaymentResponse.class);
		} catch (HttpClientErrorException.NotFound e) {
			throw new BusinessException(ErrorCode.PAYMENT_NOT_FOUND);
		} catch (RestClientException e) {
			log.warn("PortOne 결제 조회 실패: portonePaymentId={}", portonePaymentId, e);
			throw new BusinessException(ErrorCode.PAYMENT_GATEWAY_ERROR);
		}

		return PaymentGatewayInfo.of(
			response.getId(),
			response.getStatus(),
			response.getAmount() == null ? null : response.getAmount().getTotal(),
			toMethod(response.getMethod()),
			toSeoulTime(response.getPaidAt())
		);
	}

	@Override
	public void cancelPayment(String portonePaymentId, String reason) {
		try {
			portOneRestClient.post()
				.uri("/payments/{paymentId}/cancel", portonePaymentId)
				.body(PortOneCancelRequest.of(reason, portOneProperties.getStoreId()))
				.retrieve()
				.toBodilessEntity();
		} catch (RestClientException e) {
			log.warn("PortOne 결제 취소 실패: portonePaymentId={}", portonePaymentId, e);
			throw new BusinessException(ErrorCode.PAYMENT_CANCEL_FAILED);
		}
	}

	// "PaymentMethodCard" → "CARD"
	private String toMethod(PortOnePaymentResponse.Method method) {
		if (method == null || method.getType() == null) {
			return null;
		}
		return method.getType().replace(METHOD_PREFIX, "").toUpperCase();
	}

	// "2026-12-03T01:10:00Z" → 한국 시간 LocalDateTime
	private LocalDateTime toSeoulTime(String paidAt) {
		if (paidAt == null) {
			return null;
		}
		return OffsetDateTime.parse(paidAt).atZoneSameInstant(SEOUL).toLocalDateTime();
	}
}