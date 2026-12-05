package com.kimleewontech.admin.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.kimleewontech.admin.dto.response.AdminOrderDetailResponse;
import com.kimleewontech.admin.dto.response.AdminOrderStatusResponse;
import com.kimleewontech.admin.service.AdminOrderService;
import com.kimleewontech.common.response.ApiResponse;

import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/admin/orders")
public class AdminOrderController {

	private final AdminOrderService adminOrderService;

	// 주문 상태를 다음 단계로 변경 (한 단계씩만)
	@PatchMapping("/{orderId}/status")
	public ResponseEntity<ApiResponse<AdminOrderStatusResponse>> updateOrderStatus(@PathVariable Long orderId) {
		AdminOrderStatusResponse response = adminOrderService.updateOrderStatus(orderId);

		return ResponseEntity.status(HttpStatus.OK).body(ApiResponse.ok(response, HttpStatus.OK));
	}

	// 주문 상세 조회
	@GetMapping("/{orderId}")
	public ResponseEntity<ApiResponse<AdminOrderDetailResponse>> getOrderDetail(@PathVariable Long orderId) {
		AdminOrderDetailResponse response = adminOrderService.getOrderDetail(orderId);

		return ResponseEntity.status(HttpStatus.OK).body(ApiResponse.ok(response, HttpStatus.OK));
	}

}
