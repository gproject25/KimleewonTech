package com.kimleewontech.admin.dto.request;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;

// 관리자 매출 대시보드 조회 기간 (쿼리 파라미터 ?from=2026-11-01&to=2026-11-30)
@Getter
public class AdminDashboardRequest {

	// 조회 시작일 (포함)
	@NotNull(message = "조회 시작일은 필수로 입력해야 합니다.")
	private final LocalDate from;

	// 조회 종료일 (포함)
	@NotNull(message = "조회 종료일은 필수로 입력해야 합니다.")
	private final LocalDate to;

	// 쿼리 파라미터(@ModelAttribute)는 생성자로 바인딩합니다.
	public AdminDashboardRequest(@DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
		@DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
		this.from = from;
		this.to = to;
	}
}
