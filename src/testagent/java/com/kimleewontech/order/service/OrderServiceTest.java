package com.kimleewontech.order.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.*;
import static org.mockito.Mockito.mock;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.kimleewontech.cart.dto.info.CartItemInfo;
import com.kimleewontech.cart.service.CartService;
import com.kimleewontech.common.exception.BusinessException;
import com.kimleewontech.common.exception.ErrorCode;
import com.kimleewontech.common.security.auth.AuthMember;
import com.kimleewontech.order.dto.request.OrderCreateRequest;
import com.kimleewontech.order.dto.response.OrderCreateResponse;
import com.kimleewontech.order.entity.Order;
import com.kimleewontech.order.enums.OrderStatus;
import com.kimleewontech.order.repository.OrderItemRepository;
import com.kimleewontech.order.repository.OrderRepository;
import com.kimleewontech.payment.service.PaymentService;
import com.kimleewontech.product.dto.info.ProductOrderInfo;
import com.kimleewontech.product.service.ProductService;
import com.kimleewontech.user.entity.User;
import com.kimleewontech.user.service.UserService;

import jakarta.persistence.EntityManager;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

	private static final Long USER_ID = 1L;
	private static final String ADDRESS = "서울시 강남구 테헤란로 1";

	@InjectMocks
	private OrderService orderService;

	@Mock
	private OrderRepository orderRepository;
	@Mock
	private OrderItemRepository orderItemRepository;
	@Mock
	private ProductService productService;
	@Mock
	private UserService userService;
	@Mock
	private CartService cartService;
	@Mock
	private PaymentService paymentService;
	@Mock
	private EntityManager entityManager;

	private AuthMember member() {
		return AuthMember.user(USER_ID);
	}

	private User stubUser() {
		User user = mock(User.class);
		given(user.getId()).willReturn(USER_ID);
		given(userService.findUser(USER_ID)).willReturn(user);
		return user;
	}

	private OrderCreateRequest request(List<Long> cartItemIds) {
		OrderCreateRequest request = mock(OrderCreateRequest.class);
		given(request.getCartItemIds()).willReturn(cartItemIds);
		return request;
	}

	private OrderCreateRequest requestWithAddress(List<Long> cartItemIds) {
		OrderCreateRequest request = request(cartItemIds);
		given(request.getShippingAddress()).willReturn(ADDRESS);
		return request;
	}

	private CartItemInfo cartItem(Long productId, int quantity) {
		CartItemInfo info = mock(CartItemInfo.class);
		given(info.getProductId()).willReturn(productId);
		lenient().when(info.getQuantity()).thenReturn(quantity);
		return info;
	}

	private ProductOrderInfo productInfo(Long productId, String name, long price) {
		ProductOrderInfo info = mock(ProductOrderInfo.class);
		given(info.getProductId()).willReturn(productId);
		lenient().when(info.getName()).thenReturn(name);
		lenient().when(info.getPrice()).thenReturn(price);
		return info;
	}

	private void stubSaveAssignsId(Long orderId) {
		given(orderRepository.save(any(Order.class))).willAnswer(invocation -> {
			Order order = invocation.getArgument(0);
			ReflectionTestUtils.setField(order, "id", orderId);
			return order;
		});
	}

	@Test
	@DisplayName("장바구니 항목으로 주문을 생성하면 결제대기 주문 정보를 반환한다")
	void createOrder_validCartItems_returnsPendingPaymentOrder() {
		// given
		stubUser();
		OrderCreateRequest request = requestWithAddress(List.of(10L));
		CartItemInfo item1 = cartItem(100L, 2);
		given(cartService.removeCartItems(USER_ID, List.of(10L))).willReturn(List.of(item1));
		ProductOrderInfo item2 = productInfo(100L, "상품A", 5000L);
		given(productService.getOrderInfos(List.of(100L))).willReturn(List.of(item2));
		stubSaveAssignsId(77L);
		given(paymentService.createPayment(any(Order.class))).willReturn("payment-id-1");

		// when
		OrderCreateResponse response = orderService.createOrder(request, member());

		// then
		assertThat(response.getOrderId()).isEqualTo(77L);
		assertThat(response.getOrderNumber()).isNotBlank();
		assertThat(response.getTotalAmount()).isEqualTo(10000L);
		assertThat(response.getStatus()).isEqualTo(OrderStatus.PENDING_PAYMENT);
		assertThat(response.getPortonePaymentId()).isEqualTo("payment-id-1");
		then(orderRepository).should().save(any(Order.class));
		then(orderItemRepository).should().saveAll(anyList());
		then(paymentService).should().createPayment(any(Order.class));
	}

	@Test
	@DisplayName("여러 상품을 주문하면 총액이 (가격 × 수량)의 합이다")
	void createOrder_multipleProducts_totalAmountIsSumOfPriceTimesQuantity() {
		// given
		stubUser();
		OrderCreateRequest request = requestWithAddress(List.of(10L, 11L));
		CartItemInfo item3 = cartItem(100L, 2);
		CartItemInfo item4 = cartItem(200L, 3);
		given(cartService.removeCartItems(USER_ID, List.of(10L, 11L)))
			.willReturn(List.of(item3, item4));
		ProductOrderInfo item5 = productInfo(100L, "상품A", 1000L);
		ProductOrderInfo item6 = productInfo(200L, "상품B", 2500L);
		given(productService.getOrderInfos(List.of(100L, 200L)))
			.willReturn(List.of(item5, item6));
		stubSaveAssignsId(1L);
		given(paymentService.createPayment(any(Order.class))).willReturn("payment-id-2");

		// when
		OrderCreateResponse response = orderService.createOrder(request, member());

		// then
		assertThat(response.getTotalAmount()).isEqualTo(1000L * 2 + 2500L * 3);
		ArgumentCaptor<Order> captor = ArgumentCaptor.forClass(Order.class);
		then(orderRepository).should().save(captor.capture());
		assertThat(captor.getValue().getTotalAmount()).isEqualTo(9500L);
	}

	@Test
	@DisplayName("탈퇴·삭제된 회원이면 주문 생성에 실패한다")
	void createOrder_withdrawnUser_throwsUserUnauthorized() {
		// given
		OrderCreateRequest request = mock(OrderCreateRequest.class);
		given(userService.findUser(USER_ID)).willThrow(new BusinessException(ErrorCode.USER_UNAUTHORIZED));

		// when & then
		assertThatThrownBy(() -> orderService.createOrder(request, member()))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode").isEqualTo(ErrorCode.USER_UNAUTHORIZED);
		then(cartService).should(never()).removeCartItems(any(), any());
	}

	@Test
	@DisplayName("중복 주문이면 주문 생성에 실패한다")
	void createOrder_duplicateOrder_throwsCartItemNotFound() {
		// given
		stubUser();
		OrderCreateRequest request = request(List.of(10L));
		given(cartService.removeCartItems(USER_ID, List.of(10L)))
			.willThrow(new BusinessException(ErrorCode.CART_ITEM_NOT_FOUND));

		// when & then
		assertThatThrownBy(() -> orderService.createOrder(request, member()))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode").isEqualTo(ErrorCode.CART_ITEM_NOT_FOUND);
		then(productService).should(never()).deductStock(any(), anyInt());
		then(orderRepository).should(never()).save(any());
		then(paymentService).should(never()).createPayment(any());
	}

	@Test
	@DisplayName("존재하지 않거나 삭제된 상품이면 주문 생성에 실패한다")
	void createOrder_productNotFound_throwsProductNotFound() {
		// given
		stubUser();
		OrderCreateRequest request = request(List.of(10L));
		CartItemInfo item7 = cartItem(100L, 1);
		given(cartService.removeCartItems(USER_ID, List.of(10L))).willReturn(List.of(item7));
		willThrow(new BusinessException(ErrorCode.PRODUCT_NOT_FOUND)).given(productService).deductStock(100L, 1);

		// when & then
		assertThatThrownBy(() -> orderService.createOrder(request, member()))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode").isEqualTo(ErrorCode.PRODUCT_NOT_FOUND);
		then(orderRepository).should(never()).save(any());
	}

	@Test
	@DisplayName("재고가 부족하거나 판매 중이 아닌 상품이면 주문 생성에 실패한다")
	void createOrder_outOfStock_throwsOutOfStock() {
		// given
		stubUser();
		OrderCreateRequest request = request(List.of(10L));
		CartItemInfo item8 = cartItem(100L, 5);
		given(cartService.removeCartItems(USER_ID, List.of(10L))).willReturn(List.of(item8));
		willThrow(new BusinessException(ErrorCode.OUT_OF_STOCK)).given(productService).deductStock(100L, 5);

		// when & then
		assertThatThrownBy(() -> orderService.createOrder(request, member()))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode").isEqualTo(ErrorCode.OUT_OF_STOCK);
		then(productService).should(never()).markSoldOut(anyList());
		then(orderRepository).should(never()).save(any());
	}

	@Test
	@DisplayName("총 주문 금액이 0원 이하이면 주문 생성에 실패한다")
	void createOrder_zeroTotalAmount_throwsOrderAmountInvalid() {
		// given
		stubUser();
		OrderCreateRequest request = request(List.of(10L));
		CartItemInfo item9 = cartItem(100L, 2);
		given(cartService.removeCartItems(USER_ID, List.of(10L))).willReturn(List.of(item9));
		ProductOrderInfo item10 = productInfo(100L, "무료상품", 0L);
		given(productService.getOrderInfos(List.of(100L))).willReturn(List.of(item10));

		// when & then
		assertThatThrownBy(() -> orderService.createOrder(request, member()))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode").isEqualTo(ErrorCode.ORDER_AMOUNT_INVALID);
		then(orderRepository).should(never()).save(any());
		then(paymentService).should(never()).createPayment(any());
	}

	@Test
	@DisplayName("상품 ID 순서대로 재고를 차감한다")
	void createOrder_unsortedCartItems_deductsStockInProductIdOrder() {
		// given
		stubUser();
		OrderCreateRequest request = requestWithAddress(List.of(10L, 11L, 12L));
		CartItemInfo item11 = cartItem(300L, 1);
		CartItemInfo item12 = cartItem(100L, 2);
		CartItemInfo item13 = cartItem(200L, 3);
		given(cartService.removeCartItems(USER_ID, List.of(10L, 11L, 12L)))
			.willReturn(List.of(item11, item12, item13));
		ProductOrderInfo item14 = productInfo(100L, "A", 1000L);
		ProductOrderInfo item15 = productInfo(200L, "B", 1000L);
		ProductOrderInfo item16 = productInfo(300L, "C", 1000L);
		given(productService.getOrderInfos(List.of(100L, 200L, 300L)))
			.willReturn(List.of(item14, item15,
				item16));
		stubSaveAssignsId(1L);
		given(paymentService.createPayment(any(Order.class))).willReturn("payment-id-3");

		// when
		OrderCreateResponse response = orderService.createOrder(request, member());

		// then
		assertThat(response.getTotalAmount()).isEqualTo(6000L);
		InOrder inOrder = Mockito.inOrder(productService);
		then(productService).should(inOrder).deductStock(100L, 2);
		then(productService).should(inOrder).deductStock(200L, 3);
		then(productService).should(inOrder).deductStock(300L, 1);
	}
}

