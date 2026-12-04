package com.kimleewontech.order.entity;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import com.kimleewontech.common.entity.BaseEntity;
import com.kimleewontech.common.exception.BusinessException;
import com.kimleewontech.common.exception.ErrorCode;
import com.kimleewontech.order.enums.OrderStatus;
import com.kimleewontech.user.entity.User;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(name = "orders", indexes = {
	@Index(name = "idx_orders_user_id_created_at", columnList = "user_id, created_at"),
	@Index(name = "idx_orders_paid_at", columnList = "paid_at"),
	@Index(name = "idx_orders_status_created_at", columnList = "status, created_at") // 스케줄러 만료 대상 조회용
})
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Order extends BaseEntity {

	private static final DateTimeFormatter ORDER_NUMBER_DATE_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
	private static final SecureRandom RANDOM = new SecureRandom(); // 번호 추측 방지

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, unique = true, length = 30)
	private String orderNumber;

	@JoinColumn(name = "user_id")
	@ManyToOne(fetch = FetchType.LAZY)
	private User user;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private OrderStatus status;

	@Column(nullable = false)
	private Long totalAmount;

	@Column(nullable = false)
	private String shippingAddress;

	private LocalDateTime paidAt;      // 결제 확인 시각

	private LocalDateTime refundedAt;  // 환불 완료 시각

	private LocalDateTime cancelledAt; // 결제대기 주문 취소 시간 (결제기한 만료로 EXPIRED가 된 시각)

	@Builder(access = AccessLevel.PRIVATE)
	private Order(String orderNumber, User user, OrderStatus status, Long totalAmount, String shippingAddress) {
		this.orderNumber = orderNumber;
		this.user = user;
		this.status = status;
		this.totalAmount = totalAmount;
		this.shippingAddress = shippingAddress;
	}

	public static Order create(User user, Long totalAmount, String shippingAddress) {
		return Order.builder()
			.orderNumber(createOrderNumber())
			.user(user)
			.status(OrderStatus.PENDING_PAYMENT)
			.totalAmount(totalAmount)
			.shippingAddress(shippingAddress)
			.build();
	}

	// 주문 취소 가능 여부: 결제 전 (결제대기)
	public boolean isCancellable() {
		return status == OrderStatus.PENDING_PAYMENT;
	}

	// 환불 가능 여부: 결제 후 배송 준비 전 (주문완료 · 상품준비중)
	public boolean isRefundable() {
		if (status == OrderStatus.ORDERED) {
			return true;
		}
		if (status == OrderStatus.PREPARING) {
			return true;
		}
		return false;
	}

	// 배송지 변경 가능 여부: 배송 준비 전 (결제대기 · 주문완료 · 상품준비중)
	public boolean isAddressEditable() {
		if (status == OrderStatus.PENDING_PAYMENT) {
			return true;
		}
		if (status == OrderStatus.ORDERED) {
			return true;
		}
		if (status == OrderStatus.PREPARING) {
			return true;
		}
		return false;
	}

	// 배송지 변경: 변경 가능 상태가 아니면 예외
	public void updateShippingAddress(String shippingAddress) {
		if (!isAddressEditable()) {
			throw new BusinessException(ErrorCode.ORDER_ADDRESS_NOT_EDITABLE);
		}
		this.shippingAddress = shippingAddress;
	}

	// 주문 상태 변경 (결제대기 -> 주문취소)
	public void cancel() {
		if (!isCancellable()) {
			throw new BusinessException(ErrorCode.ORDER_NOT_CANCELLABLE);
		}
		this.status = OrderStatus.CANCELLED;
		this.cancelledAt = LocalDateTime.now();
	}

	// 주문 상태 변경(주문완료 · 상품준비중 -> 환불완료)
	public void refund() {
		if (!isRefundable()) {
			throw new BusinessException(ErrorCode.NOT_REFUNDABLE);
		}
		this.status = OrderStatus.REFUNDED;
		this.refundedAt = LocalDateTime.now();
	}

	// 예: 20261129143052-482193650174 (27자)
	private static String createOrderNumber() {
		String dateTime = LocalDateTime.now().format(ORDER_NUMBER_DATE_FORMAT);
		long random = RANDOM.nextLong(1_000_000_000_000L); // 0 ~ 999,999,999,999
		return dateTime + "-" + String.format("%012d", random);
	}

	// 주문 상태를 다음 단계로 변경 (주문완료 → 상품준비중 → 배송준비중 → 배송중 → 배송완료)
	public void updateNextStatus() {
		OrderStatus nextStatus = status.findNextStatus();
		if (nextStatus == null) {
			throw new BusinessException(ErrorCode.ORDER_STATUS_NOT_UPDATABLE);
		}
		this.status = nextStatus;
	}
}
