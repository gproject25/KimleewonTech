package com.kimleewontech.product.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.BDDMockito.*;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.AuditorAware;
import org.springframework.transaction.support.TransactionTemplate;

import com.kimleewontech.admin.entity.Admin;
import com.kimleewontech.admin.enums.AdminLevel;
import com.kimleewontech.admin.service.AdminService;
import com.kimleewontech.cart.service.CartService;
import com.kimleewontech.common.exception.BusinessException;
import com.kimleewontech.common.exception.ErrorCode;
import com.kimleewontech.common.storage.ImageStorage;
import com.kimleewontech.product.entity.Product;
import com.kimleewontech.product.repository.ProductRepository;
import com.kimleewontech.user.entity.User;

// 관리자 상품 서비스 테스트 (대상: deleteProduct)
@ExtendWith(MockitoExtension.class)
class AdminProductServiceTest {

	private static final Long PRODUCT_ID = 1L;
	private static final Long MEMBER_ID = 10L;

	@Mock
	private ProductRepository productRepository;

	@Mock
	private CartService cartService;

	// 이번 테스트에서는 사용하지 않는 의존성 (생성자 주입용)
	@Mock
	private AdminService adminService;

	@Mock
	private ImageStorage imageStorage;

	@Mock
	private TransactionTemplate transactionTemplate;

	@Mock
	private ApplicationEventPublisher eventPublisher;

	@Mock
	private AuditorAware<Long> auditorAware;

	@InjectMocks
	private AdminProductService adminProductService;

	private Product product;

	@BeforeEach
	void setUp() {
		Admin admin = Admin.create(mock(User.class), AdminLevel.SUPER);
		product = Product.create(admin, "게이밍 노트북", 1890000L, 10, null, "설명", null);
	}

	@Test
	@DisplayName("상품을 삭제하면 삭제 시각과 삭제한 관리자가 기록된다")
	void deleteProduct_success_recordsDeletedAtAndDeletedBy() {
		// given
		given(productRepository.findByIdAndDeletedAtIsNull(PRODUCT_ID)).willReturn(Optional.of(product));

		// when
		adminProductService.deleteProduct(PRODUCT_ID, MEMBER_ID);

		// then
		assertThat(product.isDeleted()).isTrue();
		assertThat(product.getDeletedAt()).isNotNull();
		assertThat(product.getDeletedBy()).isEqualTo(MEMBER_ID);
	}

	@Test
	@DisplayName("상품을 삭제하면 해당 상품을 모든 장바구니에서 제거한다")
	void deleteProduct_success_clearsCartByProduct() {
		// given
		given(productRepository.findByIdAndDeletedAtIsNull(PRODUCT_ID)).willReturn(Optional.of(product));

		// when
		adminProductService.deleteProduct(PRODUCT_ID, MEMBER_ID);

		// then
		then(cartService).should().clearCartByProduct(PRODUCT_ID);
		assertThat(product.isDeleted()).isTrue();
	}

	@Test
	@DisplayName("존재하지 않거나 이미 삭제된 상품이면 삭제에 실패한다")
	void deleteProduct_productNotFound_throwsException() {
		// given
		given(productRepository.findByIdAndDeletedAtIsNull(PRODUCT_ID)).willReturn(Optional.empty());

		// when & then
		assertThatThrownBy(() -> adminProductService.deleteProduct(PRODUCT_ID, MEMBER_ID))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode").isEqualTo(ErrorCode.PRODUCT_NOT_FOUND);
	}

	@Test
	@DisplayName("상품 삭제에 실패하면 장바구니는 건드리지 않는다")
	void deleteProduct_productNotFound_doesNotTouchCart() {
		// given
		given(productRepository.findByIdAndDeletedAtIsNull(PRODUCT_ID)).willReturn(Optional.empty());

		// when
		Throwable thrown = catchThrowable(() -> adminProductService.deleteProduct(PRODUCT_ID, MEMBER_ID));

		// then
		assertThat(thrown).isInstanceOf(BusinessException.class);
		then(cartService).should(never()).clearCartByProduct(any());
		then(cartService).shouldHaveNoInteractions();
	}

	@Test
	@DisplayName("삭제할 때 삭제되지 않은 상품만 조회한다")
	void deleteProduct_success_queriesOnlyNotDeletedProduct() {
		// given
		given(productRepository.findByIdAndDeletedAtIsNull(PRODUCT_ID)).willReturn(Optional.of(product));

		// when
		adminProductService.deleteProduct(PRODUCT_ID, MEMBER_ID);

		// then
		then(productRepository).should().findByIdAndDeletedAtIsNull(PRODUCT_ID);
		then(productRepository).should(never()).findById(any());
		assertThat(product.isDeleted()).isTrue();
	}
}
