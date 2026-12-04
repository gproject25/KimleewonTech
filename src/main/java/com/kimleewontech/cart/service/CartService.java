package com.kimleewontech.cart.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kimleewontech.cart.dto.info.CartItemInfo;
import com.kimleewontech.cart.dto.request.CartItemCreateRequest;
import com.kimleewontech.cart.dto.request.CartItemUpdateRequest;
import com.kimleewontech.cart.dto.response.CartItemCreateResponse;
import com.kimleewontech.cart.dto.response.CartItemUpdateResponse;
import com.kimleewontech.cart.dto.response.CartResponse;
import com.kimleewontech.cart.entity.Cart;
import com.kimleewontech.cart.entity.CartItem;
import com.kimleewontech.cart.repository.CartItemRepository;
import com.kimleewontech.cart.repository.CartRepository;
import com.kimleewontech.common.exception.BusinessException;
import com.kimleewontech.common.exception.ErrorCode;
import com.kimleewontech.product.entity.Product;
import com.kimleewontech.product.enums.ProductStatus;
import com.kimleewontech.product.service.ProductService;
import com.kimleewontech.user.service.UserService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
// 기본: 읽기 전용, 데이터 변경 메서드만 @Transactional
@Transactional(readOnly = true)
public class CartService {

	private final CartRepository cartRepository;
	private final CartItemRepository cartItemRepository;
	// 다른 도메인 Repository가 아닌 Service로 호출
	private final ProductService productService;
	private final UserService userService;

	// 내 장바구니 조회 API
	// 필요: Product 엔티티(getName, getPrice, getStock) - 응답 변환에서 사용
	public CartResponse findCart(Long userId) {

		// 1. 내 장바구니 조회 -> 없으면 빈 응답(조회만으로는 장바구니 만들지 않음)
		Optional<Cart> cart = cartRepository.findByUserId(userId);
		if (cart.isEmpty()) {
			return CartResponse.empty();
		}

		// 2. 장바구니 항목 + 상품 정보 조회
		// 응답 변환과 합계 계산 -> CartResponse.of()에서
		Long cartId = cart.get().getId();
		List<CartItem> cartItems = cartItemRepository.findAllWithProductByCartId(cartId);
		return CartResponse.of(cartId, cartItems);

	}

	// 장바구니가 있으면 반환, 없으면 새로 만들어 저장 (담기에서만 사용)
	// 흐름: 내 장바구니 조회 -> 있으면 반환, 없으면 회원 조회 후 생성 및 저장
	private Cart findOrCreateCart(Long userId) {
		Optional<Cart> cart = cartRepository.findByUserId(userId);
		if (cart.isPresent()) {
			return cart.get();
		}

		// 없거나 탈퇴 회원이면 회원쪽에서 USER_NOT_FOUND
		Cart newCart = Cart.create(userService.findUser(userId));
		return cartRepository.save(newCart);
	}

	// 장바구니 담기 API
	@Transactional
	public CartItemCreateResponse createCartItem(Long userId, CartItemCreateRequest request) {

		// 1. 상품 조회 (없거나 삭제된 상품이면 상품 쪽에서 404 PRODUCT_NOT_FOUND)
		Product product = productService.findProduct(request.getProductId());

		// 2. 판매 중단 상품이면 404(API 명세서)
		if (product.getStatus() == ProductStatus.DISCONTINUED) {
			throw new BusinessException(ErrorCode.PRODUCT_NOT_FOUND);
		}

		// 3. 품절(SOLDOUT 또는 재고 0)이면 409(API 명세)
		if (product.getStatus() == ProductStatus.SOLDOUT || product.getStock() <= 0) {
			throw new BusinessException(ErrorCode.OUT_OF_STOCK);
		}

		// 4. 내 장바구니 조회 -> 없으면 새로 생성 (담기에서만 장바구니 생성)
		Cart cart = findOrCreateCart(userId);

		// 5. 같은 상품이 이미 담겨 있는지 확인 (UK(cart_id, product_id)라 최대 1개)
		Optional<CartItem> existingCartItem =
			cartItemRepository.findByCartIdAndProductId(cart.getId(), product.getId());

		// 6. 이미 담긴 수량 (없으면 0)
		// existingQuantity 이미 있는 수량
		int existingQuantity = 0;
		if (existingCartItem.isPresent()) {
			existingQuantity = existingCartItem.get().getQuantity();
		}

		// 7. 총 수량이 재고보다 많으면 409 (API 명세)
		// 기존 + 요청 > 재고 대신 빼기로 비교 → int 오버플로우 방지
		if (request.getQuantity() > product.getStock() - existingQuantity) {
			throw new BusinessException(ErrorCode.OUT_OF_STOCK);
		}

		// 8-1. 이미 있으면 수량 합산 (변경 감지로 자동 UPDATE)
		if (existingCartItem.isPresent()) {
			CartItem cartItem = existingCartItem.get();
			cartItem.addQuantity(request.getQuantity());
			return CartItemCreateResponse.from(cartItem);
		}

		// 8-2. 없으면 새 항목으로 저장
		CartItem cartItem = CartItem.create(cart, product, request.getQuantity());
		CartItem savedCartItem = cartItemRepository.save(cartItem);
		return CartItemCreateResponse.from(savedCartItem);

	}

	// 장바구니 항목 수량 변경 API
	// 흐름: 내 장바구니 항목조회(없거나 남의 것이면 404) -> 수량 변경 -> 응답
	@Transactional
	public CartItemUpdateResponse updateCartItemQuantity(Long userId, Long cartItemId, CartItemUpdateRequest request) {

		// 1. 내 장바구니의 항목인지 함께 조회 (남의 항목이면 존재여부를 숨기고 404)
		Optional<CartItem> cartItem = cartItemRepository.findByIdAndCartUserId(cartItemId, userId);
		if (cartItem.isEmpty()) {
			throw new BusinessException(ErrorCode.CART_ITEM_NOT_FOUND);
		}
		CartItem foundCartItem = cartItem.get();

		// 2. 바꿀 수량이 상품 재고보다 많으면 409
		if (request.getQuantity() > foundCartItem.getProduct().getStock()) {
			throw new BusinessException(ErrorCode.OUT_OF_STOCK);
		}

		// 3. 수량 변경 (변경 감지로 자동 UPDATE -> save 필요없음)
		foundCartItem.updateQuantity(request.getQuantity());

		// 4. 응답으로 변환
		return CartItemUpdateResponse.from(foundCartItem);
	}

	// 장바구니 항목 삭제 API
	// 흐름: 로그인 회원의 장바구니 항목인지 확인(없거나 남의 것이면 404)
	// 그 항목 1개만 실제 삭제
	@Transactional
	public void removeCartItem(Long userId, Long cartItemId) {

		// 1. 내 장바구니의 항목인지 함께 조회
		// 남의 항목이면 존재 여부 숨기고 404
		Optional<CartItem> cartItem = cartItemRepository.findByIdAndCartUserId(cartItemId, userId);
		if (cartItem.isEmpty()) {
			throw new BusinessException(ErrorCode.CART_ITEM_NOT_FOUND);
		}

		// 2. 실제 삭제 (cart_items는 다시 담을 때 UNIQUE 충돌을 막을려고 소프트 삭제하지 않음)
		cartItemRepository.delete(cartItem.get());
	}

	// 회원 탈퇴&삭제 시 장바구니 비우기 (회원 & 관리자 영역 호출)
	// 흐름: 회원의 장바구니 조회 -> 없으면 끝
	// 있으면 항목 전체 실제 삭제
	@Transactional
	public void clearCartByUser(Long userId) {

		// 1. 회원의 장바구니 조회
		// 한 번도 안 담았으면 없을 수 있음 -> 에러 X
		Optional<Cart> cart = cartRepository.findByUserId(userId);
		if (cart.isEmpty()) {
			return;
		}

		// 2. 그 장바구니의 항목 전부 삭제
		cartItemRepository.deleteAllByCartId(cart.get().getId());
	}

	// 상품 삭제&판매 중단 시 모든 장바구니에서 그 상품 빼기(상품 담당분이 호출)
	// 흐름: 이 상품이 담긴 항목을 회원 상관없이 전부 실제 삭제
	// 없으면 0건 삭제로 끝
	@Transactional
	public void clearCartByProduct(Long productId) {
		cartItemRepository.deleteAllByProductId(productId);
	}

	/**
	 * 주문 생성 시 장바구니 항목을 삭제하고, 삭제 전 주문에 필요한 정보를 반환한다.
	 *
	 * <p>같은 주문이 동시에 두 번 들어오면 늦게 온 요청은 삭제 건수가 맞지 않아 실패한다. (중복 주문 방지)
	 *
	 * @param userId      로그인한 회원 ID
	 * @param cartItemIds 주문할 장바구니 항목 ID 목록
	 * @return 삭제된 장바구니 항목의 상품 ID와 수량
	 * @throws BusinessException CART_ITEM_NOT_FOUND 없거나 남의 장바구니 항목이 섞인 경우(존재 여부 숨김), 중복 주문 요청
	 */
	@Transactional
	public List<CartItemInfo> removeCartItems(Long userId, List<Long> cartItemIds) {
		// 내 장바구니에 있는 요청 항목만 조회
		List<CartItem> cartItems = cartItemRepository.findAllByIdInAndUserId(cartItemIds, userId);

		// 없는 항목이나 남의 항목이 섞여 있으면 404 (존재 여부 숨김)
		if (cartItems.size() != cartItemIds.size()) {
			throw new BusinessException(ErrorCode.CART_ITEM_NOT_FOUND);
		}

		// 삭제 전에 주문에 넘길 정보 생성
		List<CartItemInfo> cartItemInfos = new ArrayList<>();
		for (CartItem cartItem : cartItems) {
			CartItemInfo cartItemInfo = CartItemInfo.from(cartItem);
			cartItemInfos.add(cartItemInfo);
		}

		// 같은 주문이 동시에 2번 들어오면 늦게 온 쪽은 0건 삭제 → 예외 → 롤백
		int deletedCount = cartItemRepository.deleteAllByIdIn(cartItemIds);
		if (deletedCount != cartItemIds.size()) {
			throw new BusinessException(ErrorCode.CART_ITEM_NOT_FOUND);
		}

		return cartItemInfos;
	}
}
