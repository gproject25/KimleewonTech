package com.kimleewontech.user.dto.info;

import com.kimleewontech.user.entity.User;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

// 사용자 조회 외부 API
@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class UserOrderDetailedInfo {
	private final Long userId;
	private final String name;
	private final String email;
	private final String phone;

	public static UserOrderDetailedInfo from(User user) {
		return new UserOrderDetailedInfo(user.getId(), user.getName(), user.getEmail(), user.getPhone());
	}
}
