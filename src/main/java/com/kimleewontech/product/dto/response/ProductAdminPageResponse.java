package com.kimleewontech.product.dto.response;

import java.time.LocalDateTime;

import com.kimleewontech.admin.entity.Admin;
import com.kimleewontech.product.entity.Product;
import com.kimleewontech.product.enums.ProductStatus;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class ProductAdminPageResponse {

	// 속성
	private final Long productId;
	private final String name;
	private final Long price;
	private final Integer stock;
	private final ProductStatus status;
	private final Long adminId;
	private final String adminName;
	private final LocalDateTime createdAt;

	// 기능 : 상품 엔티티를 관리자 상품 목록 응답 DTO로 변환
	public static ProductAdminPageResponse from(Product product) {
		// 상품 등록 관리자 조회
		Admin admin = product.getAdmin();

		// 관리자 정보 기본값 설정
		Long adminId = null;
		String adminName = null;

		// 등록 관리자가 존재하는 경우에만 관리자 정보 조회
		if (admin != null) {
			adminId = admin.getId();
			adminName = admin.getUser().getName();
		}

		return new ProductAdminPageResponse(
			product.getId(),
			product.getName(),
			product.getPrice(),
			product.getStock(),
			product.getStatus(),
			adminId,
			adminName,
			product.getCreatedAt()
		);
	}
}
