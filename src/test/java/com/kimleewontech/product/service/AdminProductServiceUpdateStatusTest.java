package com.kimleewontech.product.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.BDDMockito.*;

import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.AuditorAware;

import com.kimleewontech.cart.service.CartService;
import com.kimleewontech.common.exception.BusinessException;
import com.kimleewontech.common.exception.ErrorCode;
import com.kimleewontech.product.dto.request.ProductStatusUpdateRequest;
import com.kimleewontech.product.enums.ProductStatus;
import com.kimleewontech.product.repository.ProductRepository;

// 관리자 상품 상태 변경 테스트
@ExtendWith(MockitoExtension.class)
class AdminProductServiceUpdateStatusTest {

	private static final Long PRODUCT_ID = 1L;
	private static final Long ADMIN_USER_ID = 10L;

	@Mock
	private ProductRepository productRepository;

	@Mock
	private CartService cartService;

	@Mock
	private AuditorAware<Long> auditorAware;

	@InjectMocks
	private AdminProductService adminProductService;

	@Test
	void 없거나_삭제된_상품이면_PRODUCT_NOT_FOUND이고_장바구니는_건드리지_않는다() {
		// given
		ProductStatusUpdateRequest request = mock(ProductStatusUpdateRequest.class);

		given(request.getStatus()).willReturn(ProductStatus.DISCONTINUED);
		given(auditorAware.getCurrentAuditor()).willReturn(Optional.of(ADMIN_USER_ID));

		given(productRepository.updateStatus(
			eq(PRODUCT_ID),
			eq("DISCONTINUED"),
			any(LocalDateTime.class),
			eq(ADMIN_USER_ID)
		)).willReturn(0);

		// when & then
		assertThatThrownBy(() -> adminProductService.updateStatus(PRODUCT_ID, request))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode").isEqualTo(ErrorCode.PRODUCT_NOT_FOUND);

		then(productRepository).should(never()).findByIdAndDeletedAtIsNull(any());
		then(cartService).should(never()).clearCartByProduct(any());
	}
}