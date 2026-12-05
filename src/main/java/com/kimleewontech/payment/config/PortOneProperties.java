package com.kimleewontech.payment.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
@ConfigurationProperties(prefix = "portone")
public class PortOneProperties {
	private final String apiSecret;
	private final String storeId;
	private final String webhookSecret;
}