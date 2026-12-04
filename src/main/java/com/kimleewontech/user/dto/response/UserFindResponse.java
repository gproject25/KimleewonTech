package com.kimleewontech.user.dto.response;

import java.time.LocalDateTime;

import com.kimleewontech.user.entity.User;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class UserFindResponse {

	private final Long userId;
	private final String name;
	private final String email;
	private final String phone;
	private final LocalDateTime createdAt;

	public static UserFindResponse from(User user) {
		return new UserFindResponse(
			user.getId(),
			user.getName(),
			user.getEmail(),
			user.getPhone(),
			user.getCreatedAt()
		);
	}
}