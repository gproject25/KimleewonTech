package com.kimleewontech.admin.dto.response;

import java.time.LocalDateTime;

import com.kimleewontech.admin.enums.AdminLevel;
import com.kimleewontech.user.entity.User;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class AdminUserFindResponse {

	private final Long userId;
	private final String name;
	private final String email;
	private final String phone;
	// 일반 회원은 null
	private final AdminLevel adminLevel;
	// 결제된 주문 수 (주문완료 ~ 배송완료)
	private final long orderCount;
	// 같은 기준의 결제 금액 합계
	private final long totalPaidAmount;
	private final LocalDateTime createdAt;

	public static AdminUserFindResponse of(User user, AdminLevel adminLevel, long orderCount, long totalPaidAmount) {
		return new AdminUserFindResponse(
			user.getId(),
			user.getName(),
			user.getEmail(),
			user.getPhone(),
			adminLevel,
			orderCount,
			totalPaidAmount,
			user.getCreatedAt()
		);
	}
}
