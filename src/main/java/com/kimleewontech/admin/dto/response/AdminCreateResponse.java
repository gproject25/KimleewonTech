package com.kimleewontech.admin.dto.response;

import java.time.LocalDateTime;

import com.kimleewontech.admin.entity.Admin;
import com.kimleewontech.admin.enums.AdminLevel;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class AdminCreateResponse {

	private final Long adminId;
	private final Long userId;
	private final AdminLevel adminLevel;
	private final LocalDateTime appointedAt;

	public static AdminCreateResponse from(Admin admin) {
		return new AdminCreateResponse(admin.getId(), admin.getUser().getId(), admin.getAdminLevel(),
			admin.getAppointedAt());
	}
}
