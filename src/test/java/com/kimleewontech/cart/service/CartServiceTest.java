package com.kimleewontech.cart.service;

import static org.mockito.BDDMockito.*;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.kimleewontech.cart.entity.Cart;
import com.kimleewontech.cart.repository.CartItemRepository;
import com.kimleewontech.cart.repository.CartRepository;
import com.kimleewontech.product.service.ProductService;
import com.kimleewontech.user.service.UserService;

// CartService 단위 테스트 (DB 없이 가짜 Repository로 "어떤 메서드가 불렸는지" 확인)
@ExtendWith(MockitoExtension.class)
class CartServiceTest {

	// CartService가 쓰는 것들을 전부 가짜(Mock)로 준비
	@Mock
	private CartRepository cartRepository;

	@Mock
	private CartItemRepository cartItemRepository;

	@Mock
	private ProductService productService;

	@Mock
	private UserService userService;

	// 위의 가짜들을 넣어서 만든 진짜 CartService
	@InjectMocks
	private CartService cartService;

	@Test
	void 장바구니가_있으면_회원의_장바구니_항목을_전부_삭제() {
		// given: 1번 회원에게 10번 장바구니가 있음
		Cart cart = mock(Cart.class);
		given(cart.getId()).willReturn(10L);
		given(cartRepository.findByUserId(1L)).willReturn(Optional.of(cart));

		// when
		cartService.clearCartByUser(1L);

		// then: 10번 장바구니의 항목 삭제가 불렸는지
		then(cartItemRepository).should().deleteAllByCartId(10L);
	}

	@Test
	void 장바구니가_없으면_삭제하지_않고_끝남() {
		// given: 2번 회원은 한 번도 안 담아서 장바구니가 없음
		given(cartRepository.findByUserId(2L)).willReturn(Optional.empty());

		// when
		cartService.clearCartByUser(2L);

		// then: 삭제가 불리지 않았는지 (에러 없이 끝남)
		then(cartItemRepository).should(never()).deleteAllByCartId(anyLong());
	}

	@Test
	void 상품이_담긴_장바구니_항목을_전부_삭제() {
		// when: 5번 상품 삭제·판매 중단
		cartService.clearCartByProduct(5L);

		// then: 5번 상품이 담긴 항목 삭제가 불렸는지
		then(cartItemRepository).should().deleteAllByProductId(5L);
	}
}