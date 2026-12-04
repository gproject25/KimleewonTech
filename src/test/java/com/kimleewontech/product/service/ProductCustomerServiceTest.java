package com.kimleewontech.product.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.BDDMockito.*;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import com.kimleewontech.admin.service.AdminService;
import com.kimleewontech.common.exception.BusinessException;
import com.kimleewontech.common.exception.ErrorCode;
import com.kimleewontech.common.response.PageResponse;
import com.kimleewontech.product.dto.request.ProductCustomerPageRequest;
import com.kimleewontech.product.dto.response.ProductCustomerDetailResponse;
import com.kimleewontech.product.dto.response.ProductCustomerPageResponse;
import com.kimleewontech.product.entity.Product;
import com.kimleewontech.product.enums.ProductStatus;
import com.kimleewontech.product.repository.ProductRepository;

// 고객 상품 목록 · 상세 조회 테스트
@ExtendWith(MockitoExtension.class)
class ProductCustomerServiceTest {

	@Mock
	private ProductRepository productRepository;

	@Mock
	private AdminService adminService; // ProductService 생성자에 필요

	@InjectMocks
	private ProductService productService;

	@Test
	void 목록조회_2페이지_가격낮은순이면_Spring_1페이지_price_ASC로_조회한다() {
		ProductCustomerPageRequest request = new ProductCustomerPageRequest(" 노트북 ", "PRICE_ASC", 2, 5);
		ProductCustomerPageResponse item = new ProductCustomerPageResponse(1L, "노트북", 1000L, null, false);
		PageRequest expected = PageRequest.of(1, 5, Sort.by(Sort.Direction.ASC, "price")
			.and(Sort.by(Sort.Direction.DESC, "createdAt")).and(Sort.by(Sort.Direction.DESC, "id")));
		given(productRepository.searchProducts(expected, "노트북")).willReturn(new PageImpl<>(List.of(item), expected, 6));

		PageResponse<ProductCustomerPageResponse> response = productService.findProducts(request);

		assertThat(response.getCurrentPage()).isEqualTo(2);
		assertThat(response.getTotalElements()).isEqualTo(6);
		assertThat(response.getContent()).containsExactly(item);
	}

	@Test
	void 상세조회_품절상품이면_soldOut_true() {
		Product product = mock(Product.class);
		given(product.getStatus()).willReturn(ProductStatus.SOLDOUT);
		given(productRepository.findByIdAndDeletedAtIsNull(1L)).willReturn(Optional.of(product));

		ProductCustomerDetailResponse response = productService.findCustomerProduct(1L);

		assertThat(response.isSoldOut()).isTrue();
	}

	@Test
	void 상세조회_없거나_삭제된_상품이면_PRODUCT_NOT_FOUND() {
		given(productRepository.findByIdAndDeletedAtIsNull(1L)).willReturn(Optional.empty());

		assertThatThrownBy(() -> productService.findCustomerProduct(1L))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode").isEqualTo(ErrorCode.PRODUCT_NOT_FOUND);
	}

	@Test
	void 상세조회_판매중단_상품이면_PRODUCT_NOT_FOUND() {
		Product product = mock(Product.class);
		given(product.getStatus()).willReturn(ProductStatus.DISCONTINUED);
		given(productRepository.findByIdAndDeletedAtIsNull(1L)).willReturn(Optional.of(product));

		assertThatThrownBy(() -> productService.findCustomerProduct(1L))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode").isEqualTo(ErrorCode.PRODUCT_NOT_FOUND);
	}
}