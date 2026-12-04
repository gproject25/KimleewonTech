package com.kimleewontech.product.dto.request;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import com.kimleewontech.product.enums.ProductStatus;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;

@Getter
public class ProductAdminPageRequest {

	// 속성
	private static final String DEFAULT_SORT = "LATEST";
	private static final int DEFAULT_PAGE = 1;
	private static final int DEFAULT_SIZE = 20;

	private final String keyword;

	@Min(value = 0, message = "재고 수량은 0개 이상이어야 합니다.")
	private final Integer stockLte;

	private final ProductStatus status;

	// 상품 정렬 조건
	@Pattern(regexp = "LATEST|STOCK_ASC|PRICE_ASC", message = "정렬은 LATEST, STOCK_ASC, PRICE_ASC만 가능합니다.")
	private final String sort;

	// 조회할 페이지 번호 (1부터 시작)
	@Min(value = 1, message = "페이지는 1 이상이어야 합니다.")
	private final Integer page;

	// 페이지당 조회할 상품 개수
	@Min(value = 1, message = "개수는 1개 이상이어야 합니다.")
	@Max(value = 100, message = "개수는 100개 이하여야 합니다.")
	private final Integer size;

	// 생성자
	public ProductAdminPageRequest(String keyword, Integer stockLte, ProductStatus status, String sort, Integer page,
		Integer size) {
		this.keyword = (keyword == null || keyword.isBlank()) ? null : keyword.trim();
		this.stockLte = stockLte;
		this.status = status;
		this.sort = (sort == null || sort.isBlank()) ? DEFAULT_SORT : sort.trim();
		this.page = (page == null) ? DEFAULT_PAGE : page;
		this.size = (size == null) ? DEFAULT_SIZE : size;
	}

	// 기능 : 페이징 조건 설정
	public Pageable toPageable() {

		// 상품 정렬 조건 가져오기
		Sort sort = toSort();

		// 페이지 번호, 조회 개수, 정렬 조건 설정
		Pageable pageable = PageRequest.of(page - 1, size, sort);

		// 설정된 페이징 조건 반환
		return pageable;
	}

	// 기능 : 상품 정렬 조건 설정
	private Sort toSort() {
		// 기본 정렬 조건 설정 (최신 등록순, 상품 ID 내림차순)
		Sort latest = Sort.by(Sort.Direction.DESC, "createdAt")
			.and(Sort.by(Sort.Direction.DESC, "id"));

		// 재고 오름차순 정렬
		if ("STOCK_ASC".equals(sort)) {
			return Sort.by(Sort.Direction.ASC, "stock").and(latest);

			// 가격 오름차순 정렬
		} else if ("PRICE_ASC".equals(sort)) {
			return Sort.by(Sort.Direction.ASC, "price").and(latest);

			// 기본 정렬 조건 반환
		} else {
			return latest;
		}
	}
}
