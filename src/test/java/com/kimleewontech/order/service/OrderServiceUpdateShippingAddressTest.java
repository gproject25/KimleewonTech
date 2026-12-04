package com.kimleewontech.order.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.*;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.kimleewontech.common.exception.BusinessException;
import com.kimleewontech.common.exception.ErrorCode;
import com.kimleewontech.common.security.auth.AuthMember;
import com.kimleewontech.order.dto.request.OrderUpdateRequest;
import com.kimleewontech.order.dto.response.OrderUpdateResponse;
import com.kimleewontech.order.entity.Order;
import com.kimleewontech.order.enums.OrderStatus;
import com.kimleewontech.order.repository.OrderRepository;
import com.kimleewontech.user.entity.User;

import jakarta.validation.Validation;
import jakarta.validation.Validator;

@ExtendWith(MockitoExtension.class)
class OrderServiceUpdateShippingAddressTest {

	private static final Long ORDER_ID = 1L;
	private static final Long MEMBER_ID = 10L;

	@Mock
	private OrderRepository orderRepository;

	@InjectMocks
	private OrderService orderService;

	@Captor
	private ArgumentCaptor<Collection<OrderStatus>> statuses;

	private final AuthMember member = mock(AuthMember.class);

	private Order order(OrderStatus status) {
		Order order = Order.create(mock(User.class), 30000L, "서울시 강남구");
		ReflectionTestUtils.setField(order, "status", status);
		return order;
	}

	private OrderUpdateRequest addressRequest(String address) {
		OrderUpdateRequest request = new OrderUpdateRequest();
		ReflectionTestUtils.setField(request, "shippingAddress", address);
		return request;
	}

	@Test
	void 배송_준비_전_주문은_배송지를_변경할_수_있다() {
		Order updatedOrder = order(OrderStatus.ORDERED);
		ReflectionTestUtils.setField(updatedOrder, "shippingAddress", "부산시 해운대구");
		given(member.getMemberId()).willReturn(MEMBER_ID);
		given(orderRepository.updateShippingAddressIfEditable(eq(ORDER_ID), eq(MEMBER_ID), eq("부산시 해운대구"),
			anyCollection(), any(LocalDateTime.class))).willReturn(1);
		given(orderRepository.findByIdAndUser_Id(ORDER_ID, MEMBER_ID)).willReturn(Optional.of(updatedOrder));

		OrderUpdateResponse response = orderService.updateShippingAddress(ORDER_ID, addressRequest("부산시 해운대구"), member);

		assertThat(response.getShippingAddress()).isEqualTo("부산시 해운대구");
	}

	@Test
	void 배송지_변경_조건은_결제대기_주문완료_상품준비중이다() {
		given(member.getMemberId()).willReturn(MEMBER_ID);
		given(orderRepository.updateShippingAddressIfEditable(eq(ORDER_ID), eq(MEMBER_ID), eq("부산시 해운대구"),
			anyCollection(), any(LocalDateTime.class))).willReturn(1);
		given(orderRepository.findByIdAndUser_Id(ORDER_ID, MEMBER_ID))
			.willReturn(Optional.of(order(OrderStatus.ORDERED)));

		orderService.updateShippingAddress(ORDER_ID, addressRequest("부산시 해운대구"), member);

		then(orderRepository).should().updateShippingAddressIfEditable(eq(ORDER_ID), eq(MEMBER_ID),
			eq("부산시 해운대구"), statuses.capture(), any(LocalDateTime.class));
		assertThat(statuses.getValue())
			.containsExactlyInAnyOrder(OrderStatus.PENDING_PAYMENT, OrderStatus.ORDERED, OrderStatus.PREPARING);
	}

	@Test
	void 배송_준비_이후_주문은_배송지를_변경할_수_없다() {
		given(member.getMemberId()).willReturn(MEMBER_ID);
		given(orderRepository.updateShippingAddressIfEditable(eq(ORDER_ID), eq(MEMBER_ID), eq("부산시 해운대구"),
			anyCollection(), any(LocalDateTime.class))).willReturn(0);
		given(orderRepository.findByIdAndUser_Id(ORDER_ID, MEMBER_ID))
			.willReturn(Optional.of(order(OrderStatus.SHIPPING)));

		assertThatThrownBy(() -> orderService.updateShippingAddress(ORDER_ID, addressRequest("부산시 해운대구"), member))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode").isEqualTo(ErrorCode.ORDER_ADDRESS_NOT_EDITABLE);
	}

	@Test
	void 없거나_다른_회원의_주문_배송지를_변경하면_404() {
		given(member.getMemberId()).willReturn(MEMBER_ID);
		given(orderRepository.updateShippingAddressIfEditable(eq(ORDER_ID), eq(MEMBER_ID), eq("부산시 해운대구"),
			anyCollection(), any(LocalDateTime.class))).willReturn(0);
		given(orderRepository.findByIdAndUser_Id(ORDER_ID, MEMBER_ID)).willReturn(Optional.empty());

		assertThatThrownBy(() -> orderService.updateShippingAddress(ORDER_ID, addressRequest("부산시 해운대구"), member))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode").isEqualTo(ErrorCode.ORDER_NOT_FOUND);
	}

	@Test
	void 배송지가_비었거나_255자를_넘으면_요청_검증에_실패한다() {
		Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

		assertThat(validator.validate(addressRequest(" "))).isNotEmpty();
		assertThat(validator.validate(addressRequest(null))).isNotEmpty();
		assertThat(validator.validate(addressRequest("a".repeat(256)))).isNotEmpty();
		assertThat(validator.validate(addressRequest("a".repeat(255)))).isEmpty();
	}
}
