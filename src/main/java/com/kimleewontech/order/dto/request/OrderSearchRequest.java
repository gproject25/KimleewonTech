package com.kimleewontech.order.dto.request;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;

import com.kimleewontech.order.enums.OrderPeriod;
import com.kimleewontech.order.enums.OrderSort;
import com.kimleewontech.order.enums.OrderStatus;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 고객 주문 목록 검색 조건. (GET /api/customer/orders 쿼리 파라미터)
 *
 * <p>모든 값은 선택이며, 보내지 않으면 null → 서비스에서 기본값을 적용한다.
 *
 * <ul>
 *   <li>기간은 {@code period} 또는 {@code startDate} · {@code endDate} 중 하나만 사용 (둘 다 없으면 3개월)</li>
 *   <li>URL 값은 생성자로 받음 (setter 없음)</li>
 *   <li>필드 순서 바꾸지 말 것: 생성자 인자 순서가 같이 바뀜</li>
 * </ul>
 *
 * <p>예: {@code ?keyword=셔츠&status=DELIVERED&period=ONE_YEAR&sort=OLDEST&page=1&size=10}
 */
@Getter
@AllArgsConstructor
public class OrderSearchRequest {

	@Size(max = 50)
	private String keyword;      // 상품명 검색어 (주문 당시 상품명), 없으면 전체

	private OrderStatus status;  // 주문 상태 필터, 없으면 전체 상태

	private OrderPeriod period;  // 조회 기간 (1개월 ~ 5년), startDate · endDate와 함께 쓸 수 없음

	@DateTimeFormat(iso = DateTimeFormat.ISO.DATE) // URL의 yyyy-MM-dd 문자열을 LocalDate로 변환
	private LocalDate startDate; // 직접 지정 기간의 시작일 (포함)

	@DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
	private LocalDate endDate;   // 직접 지정 기간의 종료일 (포함)

	private OrderSort sort;      // 정렬 (최신순 · 오래된 순), 없으면 최신순

	@Min(1)
	private Integer page;        // 몇 번째 페이지인지 (1부터 시작), 없으면 1

	@Min(1)
	@Max(10)
	private Integer size;        // 한 페이지에 보여줄 주문 개수, 없으면 10
}
