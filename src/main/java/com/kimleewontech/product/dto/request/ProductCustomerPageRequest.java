package com.kimleewontech.product.dto.request;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;

@Getter
public class ProductCustomerPageRequest {
	private static final String DEFAULT_SORT = "LATEST";
	private static final int DEFAULT_PAGE = 1;
	private static final int DEFAULT_SIZE = 20;

	private final String keyword;

	@Pattern(regexp = "LATEST|PRICE_ASC|PRICE_DESC", message = "정렬은 LATEST, PRICE_ASC, PRICE_DESC만 가능합니다.")
	private final String sort;

	@Min(value = 1, message = "페이지는 {value} 이상이어야 합니다.")
	private final Integer page;

	@Min(value = 1, message = "개수는 {value}개 이상이어야 합니다.")
	@Max(value = 100, message = "개수는 {value}개 이하여야 합니다.")
	private final Integer size;

	// 쿼리 파라미터(@ModelAttribute)는 생성자로 바인딩 → 값이 없으면 기본값
	public ProductCustomerPageRequest(String keyword, String sort, Integer page, Integer size) {
		this.keyword = (keyword == null || keyword.isBlank()) ? null : keyword.trim();
		this.sort = (sort == null || sort.isBlank()) ? DEFAULT_SORT : sort.trim();
		this.page = (page == null) ? DEFAULT_PAGE : page;
		this.size = (size == null) ? DEFAULT_SIZE : size;
	}

	public Pageable toPageable() {
		return PageRequest.of(page - 1, size, toSort());
	}

	private Sort toSort() {
		Sort latest = Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by(Sort.Direction.DESC, "id"));

		return switch (sort) {
			case "PRICE_ASC" -> Sort.by(Sort.Direction.ASC, "price").and(latest);
			case "PRICE_DESC" -> Sort.by(Sort.Direction.DESC, "price").and(latest);
			default -> latest;
		};
	}
}
