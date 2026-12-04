package com.kimleewontech.product.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.kimleewontech.common.response.ApiResponse;
import com.kimleewontech.common.response.PageResponse;
import com.kimleewontech.product.dto.request.ProductCustomerPageRequest;
import com.kimleewontech.product.dto.response.ProductCustomerDetailResponse;
import com.kimleewontech.product.dto.response.ProductCustomerPageResponse;
import com.kimleewontech.product.service.ProductService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/customer/products")
public class CustomerProductController {

	// 속성
	private final ProductService productService;

	// 기능 : 상품 리스트 조회
	@GetMapping
	public ResponseEntity<ApiResponse<PageResponse<ProductCustomerPageResponse>>> findProducts(
		@Valid @ModelAttribute ProductCustomerPageRequest request) {
		return ResponseEntity.status(HttpStatus.OK)
			.body(ApiResponse.ok(productService.findProducts(request), HttpStatus.OK));
	}

	// 기능 : 상품 상세 조회
	@GetMapping("/{productId}")
	public ResponseEntity<ApiResponse<ProductCustomerDetailResponse>> findCustomerProduct(
		@PathVariable Long productId) {
		return ResponseEntity.status(HttpStatus.OK)
			.body(ApiResponse.ok(productService.findCustomerProduct(productId), HttpStatus.OK));
	}

}
