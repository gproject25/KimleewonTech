package com.kimleewontech.order.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.kimleewontech.common.response.ApiResponse;
import com.kimleewontech.common.response.PageResponse;
import com.kimleewontech.common.security.auth.AuthMember;
import com.kimleewontech.order.dto.request.OrderCreateRequest;
import com.kimleewontech.order.dto.request.OrderSearchRequest;
import com.kimleewontech.order.dto.request.OrderUpdateRequest;
import com.kimleewontech.order.dto.response.OrderCancelResponse;
import com.kimleewontech.order.dto.response.OrderCreateResponse;
import com.kimleewontech.order.dto.response.OrderDetailResponse;
import com.kimleewontech.order.dto.response.OrderSummaryResponse;
import com.kimleewontech.order.dto.response.OrderUpdateResponse;
import com.kimleewontech.order.service.OrderService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/customer/orders")
public class OrderController {

	private final OrderService orderService;

	@PostMapping
	public ResponseEntity<ApiResponse<OrderCreateResponse>> createOrder(
		@Valid @RequestBody OrderCreateRequest request, @AuthenticationPrincipal AuthMember member) {

		OrderCreateResponse response = orderService.createOrder(request, member);

		return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(response, HttpStatus.CREATED));
	}

	@GetMapping("/{orderId}")
	public ResponseEntity<ApiResponse<OrderDetailResponse>> findOrder(@PathVariable Long orderId,
		@AuthenticationPrincipal AuthMember member) {

		OrderDetailResponse response = orderService.findOrder(orderId, member);

		return ResponseEntity.ok(ApiResponse.ok(response, HttpStatus.OK));
	}

	@GetMapping
	public ResponseEntity<ApiResponse<PageResponse<OrderSummaryResponse>>> findOrderList(
		@Valid @ModelAttribute OrderSearchRequest request, @AuthenticationPrincipal AuthMember member) {

		PageResponse<OrderSummaryResponse> response = orderService.findOrderList(request, member);

		return ResponseEntity.ok(ApiResponse.ok(response, HttpStatus.OK));
	}

	@PatchMapping("/{orderId}/shipping-addresses")
	public ResponseEntity<ApiResponse<OrderUpdateResponse>> updateShippingAddress(@PathVariable Long orderId,
		@Valid @RequestBody OrderUpdateRequest request, @AuthenticationPrincipal AuthMember member) {

		OrderUpdateResponse response = orderService.updateShippingAddress(orderId, request, member);

		return ResponseEntity.ok(ApiResponse.ok(response, HttpStatus.OK));
	}

	@PostMapping("/{orderId}/cancel")
	public ResponseEntity<ApiResponse<OrderCancelResponse>> cancelOrder(@PathVariable Long orderId,
		@AuthenticationPrincipal AuthMember member) {

		OrderCancelResponse response = orderService.cancelOrder(orderId, member);

		return ResponseEntity.ok(ApiResponse.ok(response, HttpStatus.OK));
	}
}
