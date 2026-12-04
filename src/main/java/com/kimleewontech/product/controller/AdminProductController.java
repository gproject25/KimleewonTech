package com.kimleewontech.product.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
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
import com.kimleewontech.product.dto.request.ProductAdminPageRequest;
import com.kimleewontech.product.dto.request.ProductCreateRequest;
import com.kimleewontech.product.dto.request.ProductStatusUpdateRequest;
import com.kimleewontech.product.dto.request.ProductStockUpdateRequest;
import com.kimleewontech.product.dto.request.ProductUpdateRequest;
import com.kimleewontech.product.dto.response.ProductAdminPageResponse;
import com.kimleewontech.product.dto.response.ProductCreateResponse;
import com.kimleewontech.product.dto.response.ProductStatusUpdateResponse;
import com.kimleewontech.product.dto.response.ProductStockUpdateResponse;
import com.kimleewontech.product.dto.response.ProductUpdateResponse;
import com.kimleewontech.product.service.AdminProductService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/admin/products")
public class AdminProductController {

	// 속성
	private final AdminProductService adminProductService;

	// 기능 : 관리자 상품 재고 변경
	@PatchMapping("/{productId}/stocks")
	public ResponseEntity<ApiResponse<ProductStockUpdateResponse>> updateStock(
		@PathVariable Long productId,
		@Valid @RequestBody ProductStockUpdateRequest request) {
		// 상품 재고 변경 서비스 호출
		ProductStockUpdateResponse response = adminProductService.updateStock(productId, request);

		// 공통 응답 형식으로 변환하여 반환
		return ResponseEntity.status(HttpStatus.OK).body(ApiResponse.ok(response, HttpStatus.OK));
	}

	// 기능 : 관리자 상품 정보 수정
	@PatchMapping(value = "/{productId}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<ApiResponse<ProductUpdateResponse>> updateProduct(
		@PathVariable Long productId,
		@Valid @ModelAttribute ProductUpdateRequest request) {
		// 상품 정보 수정 서비스 호출
		ProductUpdateResponse response = adminProductService.updateProduct(productId, request);

		// 공통 응답 형식으로 변환하여 반환
		return ResponseEntity.status(HttpStatus.OK).body(ApiResponse.ok(response, HttpStatus.OK));
	}

	// 기능 : 관리자 상품 등록
	@PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<ApiResponse<ProductCreateResponse>> createProduct(
		@AuthenticationPrincipal AuthMember authMember,
		@Valid @ModelAttribute ProductCreateRequest request) {
		// 상품 등록 서비스 호출
		ProductCreateResponse response = adminProductService.createProduct(authMember.getMemberId(), request);

		// 공통 응답 형식으로 변환하여 반환
		return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(response, HttpStatus.CREATED));
	}

	// 기능 : 관리자 상품 목록 조회
	@GetMapping
	public ResponseEntity<ApiResponse<PageResponse<ProductAdminPageResponse>>> findAdminProducts(
		@Valid @ModelAttribute ProductAdminPageRequest request) {
		// 관리자 상품 목록 조회 서비스 호출
		PageResponse<ProductAdminPageResponse> response = adminProductService.findAdminProducts(request);

		// 공통 응답 형식으로 변환하여 반환
		return ResponseEntity.status(HttpStatus.OK).body(ApiResponse.ok(response, HttpStatus.OK));
	}

	// 기능 : 관리자 상품 상태 변경
	@PatchMapping("/{productId}/statuses")
	public ResponseEntity<ApiResponse<ProductStatusUpdateResponse>> updateStatus(
		@PathVariable Long productId,
		@Valid @RequestBody ProductStatusUpdateRequest request) {
		// 상품 상태 변경 및 장바구니 정리 서비스 호출
		ProductStatusUpdateResponse response = adminProductService.updateStatus(productId, request);

		// 공통 응답 형식으로 변환하여 반환
		return ResponseEntity.status(HttpStatus.OK).body(ApiResponse.ok(response, HttpStatus.OK));
	}

	// 기능 : 관리자 상품 삭제 (Soft Delete)
	@DeleteMapping("/{productId}")
	public ResponseEntity<Void> deleteProduct(
		@PathVariable Long productId,
		@AuthenticationPrincipal AuthMember member) {

		//상품 삭제 및 장바구니 정리
		adminProductService.deleteProduct(productId, member.getMemberId());

		return ResponseEntity.noContent().build();
	}
}
