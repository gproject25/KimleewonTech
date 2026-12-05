package com.kimleewontech.payment.gateway;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import com.kimleewontech.common.exception.BusinessException;
import com.kimleewontech.common.exception.ErrorCode;
import com.kimleewontech.payment.config.PortOneProperties;
import com.kimleewontech.payment.dto.info.PaymentGatewayInfo;

class PortOneClientTest {

	private static final String BASE_URL = "https://api.portone.io";
	private static final String PAYMENT_ID = "payment-test";
	private static final String STORE_ID = "store-test";
	private static final String GET_URL = BASE_URL + "/payments/" + PAYMENT_ID + "?storeId=" + STORE_ID;

	private MockRestServiceServer server;
	private PortOneClient portOneClient;

	@BeforeEach
	void setUp() {
		RestClient.Builder builder = RestClient.builder().baseUrl(BASE_URL);
		server = MockRestServiceServer.bindTo(builder).build();
		portOneClient = new PortOneClient(builder.build(),
			new PortOneProperties("secret-test", STORE_ID, "webhook-secret-test"));
	}

	@Test
	@DisplayName("결제 조회 성공: PortOne 응답을 PaymentGatewayInfo로 변환")
	void getPayment() {
		// given
		String responseBody = """
			{
			  "id": "payment-test",
			  "status": "PAID",
			  "amount": { "total": 10000, "paid": 10000 },
			  "method": { "type": "PaymentMethodCard" },
			  "paidAt": "2026-12-03T01:00:00Z",
			  "orderName": "테스트 주문"
			}
			""";
		server.expect(requestTo(GET_URL))
			.andExpect(method(HttpMethod.GET))
			.andRespond(withSuccess(responseBody, MediaType.APPLICATION_JSON));

		// when
		PaymentGatewayInfo info = portOneClient.getPayment(PAYMENT_ID);

		// then
		assertThat(info.getPortonePaymentId()).isEqualTo(PAYMENT_ID);
		assertThat(info.isPaid()).isTrue();
		assertThat(info.getAmount()).isEqualTo(10000L);
		assertThat(info.getMethod()).isEqualTo("CARD");
		assertThat(info.getPaidAt()).isEqualTo(LocalDateTime.of(2026, 12, 3, 1, 0));
		server.verify();
	}

	@Test
	@DisplayName("결제 조회: PortOne에 결제가 없으면(404) PAYMENT_NOT_FOUND")
	void getPayment_notFound() {
		// given
		server.expect(requestTo(GET_URL))
			.andRespond(withResourceNotFound());

		// when & then
		assertThatThrownBy(() -> portOneClient.getPayment(PAYMENT_ID))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode")
			.isEqualTo(ErrorCode.PAYMENT_NOT_FOUND);
	}

	@Test
	@DisplayName("결제 조회: PortOne 오류면 PAYMENT_GATEWAY_ERROR")
	void getPayment_fail() {
		// given
		server.expect(requestTo(GET_URL)).andRespond(withServerError());

		// when & then
		assertThatThrownBy(() -> portOneClient.getPayment(PAYMENT_ID))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode")
			.isEqualTo(ErrorCode.PAYMENT_GATEWAY_ERROR);
	}

	@Test
	@DisplayName("결제 취소 성공: 취소 사유와 storeId를 담아 POST 요청")
	void cancelPayment() {
		// given
		server.expect(requestTo(BASE_URL + "/payments/" + PAYMENT_ID + "/cancel"))
			.andExpect(method(HttpMethod.POST))
			.andExpect(jsonPath("$.reason").value("고객 요청"))
			.andExpect(jsonPath("$.storeId").value(STORE_ID))
			.andRespond(withSuccess());

		// when
		portOneClient.cancelPayment(PAYMENT_ID, "고객 요청");

		// then
		server.verify();
	}

	@Test
	@DisplayName("결제 취소: PortOne 오류면 PAYMENT_CANCEL_FAILED")
	void cancelPayment_fail() {
		// given
		server.expect(requestTo(BASE_URL + "/payments/" + PAYMENT_ID + "/cancel"))
			.andRespond(withServerError());

		// when & then
		assertThatThrownBy(() -> portOneClient.cancelPayment(PAYMENT_ID, "고객 요청"))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode")
			.isEqualTo(ErrorCode.PAYMENT_CANCEL_FAILED);
	}
}