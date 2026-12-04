package com.kimleewontech.admin.dto.request;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import com.kimleewontech.order.enums.OrderStatus;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Getter;

// 관리자 주문 목록 검색 조건 (쿼리 파라미터 ?keyword=&status=&page=&size=)
@Getter
public class AdminOrderSearchRequest {

	private static final int DEFAULT_PAGE = 1;
	private static final int DEFAULT_SIZE = 20;

	// 주문번호 또는 회원 이메일 검색어 (없으면 전체)
	private final String keyword;

	// 주문 상태 필터 (없으면 전체 상태)
	private final OrderStatus status;

	// 페이지 번호 (1부터)
	@Min(value = 1, message = "페이지는 1 이상이어야 합니다.")
	private final Integer page;

	// 페이지 크기
	@Min(value = 1, message = "페이지 크기는 1 이상이어야 합니다.")
	@Max(value = 100, message = "페이지 크기는 100 이하여야 합니다.")
	private final Integer size;

	// 쿼리 파라미터(@ModelAttribute)는 생성자로 바인딩합니다. 값이 없으면 기본값을 씁니다. (기본 생성자를 만들면 값이 안 들어가요)
	public AdminOrderSearchRequest(String keyword, OrderStatus status, Integer page, Integer size) {
		this.keyword = (keyword == null || keyword.isBlank()) ? null : keyword.trim();
		this.status = status;
		this.page = (page == null) ? DEFAULT_PAGE : page;
		this.size = (size == null) ? DEFAULT_SIZE : size;
	}

	// 화면의 1부터 시작하는 페이지를 Spring의 0부터 시작하는 페이지로 바꿉니다. (최근 주문부터)
	public Pageable toPageable() {
		return PageRequest.of(page - 1, size, Sort.by(Sort.Direction.DESC, "id"));
	}
}