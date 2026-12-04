package com.kimleewontech.payment.gateway;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class PortOneCancelRequest {

	private final String reason;
	private final String storeId;

	public static PortOneCancelRequest of(String reason, String storeId) {
		return new PortOneCancelRequest(reason, storeId);
	}
}
