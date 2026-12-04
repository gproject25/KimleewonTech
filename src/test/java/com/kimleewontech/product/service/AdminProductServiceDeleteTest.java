package com.kimleewontech.product.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.BDDMockito.*;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.kimleewontech.admin.entity.Admin;
import com.kimleewontech.admin.service.AdminService;
import com.kimleewontech.cart.service.CartService;
import com.kimleewontech.common.exception.BusinessException;
import com.kimleewontech.common.exception.ErrorCode;
import com.kimleewontech.product.entity.Product;
import com.kimleewontech.product.repository.ProductRepository;

// 관리자 상품 삭제 테스트
@ExtendWith(MockitoExtension.class)
class AdminProductServiceDeleteTest {

	private static final Long PRODUCT_ID = 1L;
	private static final Long ADMIN_USER_ID = 10L;

	@Mock
	private ProductRepository productRepository;

	@Mock
	private AdminService adminService;

	@Mock
	private CartService cartService;

	@InjectMocks
	private AdminProductService adminProductService;

	private Product product() {
		return Product.create(mock(Admin.class), "게이밍 노트북", 1890000L, 10, null, "설명", null);
	}

	@Test
	void 삭제하면_삭제시각과_삭제한_관리자가_기록되고_장바구니에서_제거된다() {
		// given
		Product product = product();
		given(productRepository.findByIdAndDeletedAtIsNull(PRODUCT_ID)).willReturn(Optional.of(product));

		// when
		adminProductService.deleteProduct(PRODUCT_ID, ADMIN_USER_ID);

		// then
		assertThat(product.isDeleted()).isTrue();
		assertThat(product.getDeletedBy()).isEqualTo(ADMIN_USER_ID);
		then(cartService).should().clearCartByProduct(PRODUCT_ID);
	}

	@Test
	void 없거나_이미_삭제된_상품이면_PRODUCT_NOT_FOUND이고_장바구니는_건드리지_않는다() {
		// given
		given(productRepository.findByIdAndDeletedAtIsNull(PRODUCT_ID)).willReturn(Optional.empty());

		// when & then
		assertThatThrownBy(() -> adminProductService.deleteProduct(PRODUCT_ID, ADMIN_USER_ID))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode").isEqualTo(ErrorCode.PRODUCT_NOT_FOUND);

		then(cartService).should(never()).clearCartByProduct(any());
	}
}