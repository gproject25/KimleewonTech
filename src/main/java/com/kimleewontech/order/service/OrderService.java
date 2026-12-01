package com.kimleewontech.order.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kimleewontech.cart.dto.info.CartItemInfo;
import com.kimleewontech.cart.service.CartService;
import com.kimleewontech.common.exception.BusinessException;
import com.kimleewontech.common.exception.ErrorCode;
import com.kimleewontech.common.security.auth.AuthMember;
import com.kimleewontech.order.dto.request.OrderCreateRequest;
import com.kimleewontech.order.dto.response.OrderCreateResponse;
import com.kimleewontech.order.entity.Order;
import com.kimleewontech.order.entity.OrderItem;
import com.kimleewontech.order.repository.OrderItemRepository;
import com.kimleewontech.order.repository.OrderRepository;
import com.kimleewontech.product.dto.info.ProductOrderInfo;
import com.kimleewontech.product.entity.Product;
import com.kimleewontech.product.service.ProductService;
import com.kimleewontech.user.entity.User;
import com.kimleewontech.user.service.UserService;

import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OrderService {

	private final OrderRepository orderRepository;
	private final OrderItemRepository orderItemRepository;
	private final ProductService productService;
	private final UserService userService;
	private final CartService cartService;
	private final EntityManager entityManager;

	/**
	 * 장바구니 항목으로 주문을 생성한다. (결제대기 상태)
	 *
	 * <p>처리 순서
	 * <ol>
	 *   <li>회원 검증</li>
	 *   <li>장바구니 항목 삭제 (중복 주문 방지)</li>
	 *   <li>재고 차감 (상품 ID 순, 데드락 방지)</li>
	 *   <li>재고 0인 상품 품절 처리</li>
	 *   <li>주문 · 주문 항목 저장</li>
	 * </ol>
	 *
	 * <p>중간에 하나라도 실패하면 전체 롤백된다.
	 *
	 * @param request 주문할 장바구니 항목 ID 목록과 배송지
	 * @param member  로그인한 회원
	 * @return 생성된 주문의 ID, 주문번호, 총액, 상태
	 * @throws BusinessException USER_UNAUTHORIZED 탈퇴·삭제된 회원
	 * @throws BusinessException CART_ITEM_NOT_FOUND 없거나 남의 장바구니 항목, 같은 주문의 중복 요청
	 * @throws BusinessException PRODUCT_NOT_FOUND 없거나 삭제된 상품
	 * @throws BusinessException OUT_OF_STOCK 재고 부족 또는 판매 중이 아닌 상품
	 */
	@Transactional
	public OrderCreateResponse createOrder(OrderCreateRequest request, AuthMember member) {

		// 탈퇴, 삭제된 회원인지 검증 (토큰 만료 전이면 주문 생성 가능)
		User user = userService.findUser(member.getMemberId());

		// 장바구니 user ==  주문 생성 회원 같은지
		// 같은 주문이 2번 들어왔을 경우 (장바구니 벌크 삭제 후 삭제된 cartItems와 요청한 cartItems 비교 후 수량 맞지 않으면 Error)
		List<CartItemInfo> cartItemInfos = cartService.removeCartItems(user.getId(), request.getCartItemIds());

		//  재고 차감(존재하지 않는 상품, 재고가 0, 단종된 상품일 경우 -> error)
		// 상품 ID 순으로 정렬해서 차감 (여러 주문이 같은 상품들을 동시에 차감할 때 락 잡는 순서를 통일해 데드락 방지)
		List<CartItemInfo> sortedCartItemInfos = new ArrayList<>(cartItemInfos);
		sortedCartItemInfos.sort(Comparator.comparing(CartItemInfo::getProductId));

		List<Long> productIds = new ArrayList<>();
		for (CartItemInfo cartItemInfo : sortedCartItemInfos) {
			Long productId = cartItemInfo.getProductId();
			int quantity = cartItemInfo.getQuantity();
			productService.deductStock(productId, quantity);
			productIds.add(productId);
		}

		// 재고 0이면 품절처리
		productService.markSoldOut(productIds);

		// 주문 스냅샷용 상품 정보 조회
		List<ProductOrderInfo> productOrderInfos = productService.getOrderInfos(productIds);

		// 상품 ID -> 상품 스냅샷 (ID로 바로 찾기 위해)
		Map<Long, ProductOrderInfo> productOrderInfoMap = new HashMap<>();
		for (ProductOrderInfo productOrderInfo : productOrderInfos) {
			productOrderInfoMap.put(productOrderInfo.getProductId(), productOrderInfo);
		}

		// 총 주문 금액
		long totalAmount = 0L;
		for (CartItemInfo cartItemInfo : cartItemInfos) {
			ProductOrderInfo productOrderInfo = productOrderInfoMap.get(cartItemInfo.getProductId());
			totalAmount += (long)productOrderInfo.getPrice() * cartItemInfo.getQuantity();
		}

		// PortOne은 0원 결제가 불가능 → 결제대기로 방치되지 않도록 생성 단계에서 차단
		if (totalAmount <= 0) {
			throw new BusinessException(ErrorCode.ORDER_AMOUNT_INVALID);
		}

		// 주문 엔티티 저장
		Order order = Order.create(user, totalAmount, request.getShippingAddress());

		// 주문 저장 (OrderItem이 order를 참조하므로 먼저 저장)
		orderRepository.save(order);

		// 주문 항목 엔티티 저장
		List<OrderItem> orderItems = new ArrayList<>();
		for (CartItemInfo cartItemInfo : cartItemInfos) {
			ProductOrderInfo productOrderInfo = productOrderInfoMap.get(cartItemInfo.getProductId());
			// FK 연결용 프록시 (존재·삭제 여부는 getOrderInfos에서 이미 검증 → 추가 쿼리 없음)
			Product product = entityManager.getReference(Product.class, cartItemInfo.getProductId());

			OrderItem orderItem = OrderItem.create(
				order,
				product,
				productOrderInfo.getName(),
				(long)productOrderInfo.getPrice(),
				cartItemInfo.getQuantity()
			);
			orderItems.add(orderItem);
		}

		// 주문 항목 저장
		orderItemRepository.saveAll(orderItems);

		// 엔티티 -> dto
		return OrderCreateResponse.from(order);
	}

	/**
	 * 결제대기 주문을 결제기한 만료(EXPIRED)로 바꾸고 주문 항목별 재고를 복구한다. (스케줄러 만료 처리)
	 *
	 * <p>그사이 결제됐거나 이미 만료된 주문이면 아무것도 하지 않는다.
	 *
	 * @param orderId 만료 대상 주문 ID
	 * @throws BusinessException PRODUCT_NOT_FOUND 재고를 복구할 상품이 없는 경우 (EXPIRED 변경도 함께 롤백)
	 */
	@Transactional
	public void cancelPendingOrder(Long orderId) {
		// 조건부 UPDATE: 0건이면 그사이 결제됐거나 이미 만료된 주문이라 아무것도 하지 않음
		int updatedRows = orderRepository.cancelIfPending(orderId, LocalDateTime.now());
		if (updatedRows == 0) {
			return;
		}

		// 주문 항목별 재고 복구 (상품 ID 순)
		List<OrderItem> orderItems = orderItemRepository.findAllByOrder_IdOrderByProduct_IdAsc(orderId);
		for (OrderItem orderItem : orderItems) {
			productService.restoreStock(orderItem.getProduct().getId(), orderItem.getQuantity());
		}

		// TODO (2단계) payments READY → CANCELLED
	}

}
