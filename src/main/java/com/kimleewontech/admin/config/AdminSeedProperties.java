package com.kimleewontech.admin.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
@ConfigurationProperties(prefix = "admin.seed")
public class AdminSeedProperties {

	private final String name;
	private final String email;
	private final String password;
	private final String phone;

	// 네 값이 모두 있어야 시드를 만들 수 있습니다. 하나라도 없으면 건너뜁니다.
	public boolean isConfigured() {
		return hasText(name) && hasText(email) && hasText(password) && hasText(phone);
	}

	private boolean hasText(String value) {
		return value != null && !value.isBlank();
	}
}
