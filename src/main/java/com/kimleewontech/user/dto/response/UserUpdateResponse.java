package com.kimleewontech.user.dto.response;

import com.kimleewontech.user.entity.User;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class UserUpdateResponse {

	private final Long userId;
	private final String name;
	private final String email;
	private final String phone;

	public static UserUpdateResponse from(User user) {
		return new UserUpdateResponse(
			user.getId(),
			user.getName(),
			user.getEmail(),
			user.getPhone()
		);
	}
}