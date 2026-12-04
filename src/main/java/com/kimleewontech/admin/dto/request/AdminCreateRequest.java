package com.kimleewontech.admin.dto.request;

import com.kimleewontech.admin.enums.AdminLevel;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class AdminCreateRequest {

	@NotNull(message = "회원 ID는 필수입니다.")
	private Long userId;

	@NotNull(message = "관리자 등급은 필수입니다.")
	private AdminLevel adminLevel;
}
