package com.kimleewontech.admin.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.kimleewontech.admin.dto.request.AdminOrderSearchRequest;
import com.kimleewontech.admin.dto.response.AdminOrderFindResponse;
import com.kimleewontech.admin.service.AdminOrderService;
import com.kimleewontech.common.response.ApiResponse;
import com.kimleewontech.common.response.PageResponse;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

// 관리자의 주문 조회 API
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/admin/orders")
public class AdminOrderQueryController {

	private final AdminOrderService adminOrderService;

	// 관리자 주문 목록: 주문번호/회원 이메일 검색, 상태 필터, 페이징
	@GetMapping
	public ResponseEntity<ApiResponse<PageResponse<AdminOrderFindResponse>>> findOrders(@Valid @ModelAttribute
	AdminOrderSearchRequest request) {
		PageResponse<AdminOrderFindResponse> response = adminOrderService.findOrders(request.getKeyword(),
			request.getStatus(), request.toPageable());
		return ResponseEntity.status(HttpStatus.OK).body(ApiResponse.ok(response, HttpStatus.OK));
	}
}
