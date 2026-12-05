package com.kimleewontech.common.config;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.module.SimpleModule;
import tools.jackson.databind.ser.std.StdSerializer;

// 응답 JSON의 LocalDateTime(DB에 UTC로 저장)을 "2026-12-04T07:17:00Z"로 만듭니다.
// → 브라우저가 사용자 시간대로 변환해서 보여 줍니다.
@Configuration
public class JacksonConfig {

	private static final DateTimeFormatter UTC_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss'Z'");

	@Bean
	public SimpleModule utcLocalDateTimeModule() {
		SimpleModule module = new SimpleModule();
		module.addSerializer(LocalDateTime.class, new StdSerializer<>(LocalDateTime.class) {
			@Override
			public void serialize(LocalDateTime value, JsonGenerator gen, SerializationContext ctxt) {
				gen.writeString(value.format(UTC_FORMAT));
			}
		});
		return module;
	}
}