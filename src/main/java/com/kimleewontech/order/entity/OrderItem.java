package com.kimleewontech.order.entity;

import com.kimleewontech.common.entity.BaseEntity;
import com.kimleewontech.product.entity.Product;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(name = "order_items")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class OrderItem extends BaseEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "order_id", nullable = false) // 팀 규칙(FK NULL 허용)의 예외: 주문 없는 주문 항목은 없음
	private Order order;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "product_id")
	private Product product;

	@Column(nullable = false, length = 100)
	private String productName; // 스냅샷

	@Column(nullable = false)
	private Long unitPrice;     // 주문 당시 단가, 스냅샷

	@Column(nullable = false)
	private Integer quantity;   // 수량

	@Builder(access = AccessLevel.PRIVATE)
	private OrderItem(Order order, Product product, String productName, Long unitPrice, Integer quantity) {
		this.order = order;
		this.product = product;
		this.productName = productName;
		this.unitPrice = unitPrice;
		this.quantity = quantity;
	}

	public static OrderItem create(Order order, Product product, String productName, Long unitPrice, Integer quantity) {
		return OrderItem.builder()
			.order(order)
			.product(product)
			.productName(productName)
			.unitPrice(unitPrice)
			.quantity(quantity)
			.build();
	}
}
