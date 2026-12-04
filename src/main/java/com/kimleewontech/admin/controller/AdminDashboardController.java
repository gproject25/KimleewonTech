package com.kimleewontech.admin.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.kimleewontech.admin.dto.request.AdminDashboardRequest;
import com.kimleewontech.admin.dto.response.AdminDashboardResponse;
import com.kimleewontech.admin.service.AdminDashboardService;
import com.kimleewontech.common.response.ApiResponse;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

// 관리자 매출 대시보드
@RestController
@RequestMapping("/api/admin/dashboards")
@RequiredArgsConstructor
public class AdminDashboardController {

	private final AdminDashboardService adminDashboardService;

	// 기간 매출 조회 (GET /api/admin/dashboards?from=2026-11-01&to=2026-11-30)
	@GetMapping
	public ResponseEntity<ApiResponse<AdminDashboardResponse>> findDashboard(
		@Valid @ModelAttribute AdminDashboardRequest request) {

		AdminDashboardResponse response = adminDashboardService.findDashboard(request.getFrom(), request.getTo());

		return ResponseEntity.status(HttpStatus.OK).body(ApiResponse.ok(response, HttpStatus.OK));
	}
}