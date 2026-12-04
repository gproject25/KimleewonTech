package com.kimleewontech.cart.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.kimleewontech.cart.dto.request.CartItemCreateRequest;
import com.kimleewontech.cart.dto.request.CartItemUpdateRequest;
import com.kimleewontech.cart.dto.response.CartItemCreateResponse;
import com.kimleewontech.cart.dto.response.CartItemUpdateResponse;
import com.kimleewontech.cart.dto.response.CartResponse;
import com.kimleewontech.cart.service.CartService;
import com.kimleewontech.common.response.ApiResponse;
import com.kimleewontech.common.security.auth.AuthMember;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

// 장바구니 API(요청 검증 + 응답 변환만, 로직은 Service)
@RestController
@RequiredArgsConstructor
// me = 로그인한 나 (토큰으로 판단)
@RequestMapping("/api/customer/carts")
public class CartController {

	private final CartService cartService;

	// 내 장바구니 조회
	@GetMapping("/me")
	public ResponseEntity<ApiResponse<CartResponse>> findCart(@AuthenticationPrincipal AuthMember member) {

		CartResponse response = cartService.findCart(member.getMemberId());
		return ResponseEntity.status(HttpStatus.OK)
			.body(ApiResponse.ok(response, HttpStatus.OK));

	}

	// 장바구니 담기
	@PostMapping("/me/items")
	public ResponseEntity<ApiResponse<CartItemCreateResponse>> createCartItem(
		@AuthenticationPrincipal AuthMember member, @Valid @RequestBody CartItemCreateRequest request
	) {
		CartItemCreateResponse response = cartService.createCartItem(member.getMemberId(), request);
		return ResponseEntity.status(HttpStatus.CREATED)
			.body(ApiResponse.ok(response, HttpStatus.CREATED));
	}

	// 장바구니 항목 수량 변경(200 응답)
	// 흐름: 로그인 회원 + 항목 ID + 바꿀 수량 -> Service에서 변경
	@PatchMapping("/me/items/{cartItemId}")
	public ResponseEntity<ApiResponse<CartItemUpdateResponse>> updateCartItemQuantity(
		@AuthenticationPrincipal AuthMember member,
		@PathVariable Long cartItemId,
		@Valid @RequestBody CartItemUpdateRequest request
	) {
		CartItemUpdateResponse response = cartService.updateCartItemQuantity(member.getMemberId(), cartItemId, request);
		return ResponseEntity.status(HttpStatus.OK).body(ApiResponse.ok(response, HttpStatus.OK));
	}

	// 장바구니 항목 삭제
	// 흐름: 로그인 회원의 장바구니 항목 1개를 삭제 -> 204(본문 없음) 응답
	@DeleteMapping("/me/items/{cartItemId}")
	public ResponseEntity<Void> removeCartItem(@AuthenticationPrincipal AuthMember member,
		@PathVariable Long cartItemId) {
		cartService.removeCartItem(member.getMemberId(), cartItemId);
		return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
	}
}
