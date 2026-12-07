package com.kimleewontech.order.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kimleewontech.cart.dto.info.CartItemInfo;
import com.kimleewontech.cart.service.CartService;
import com.kimleewontech.common.exception.BusinessException;
import com.kimleewontech.common.exception.ErrorCode;
import com.kimleewontech.common.response.PageResponse;
import com.kimleewontech.common.security.auth.AuthMember;
import com.kimleewontech.common.util.EscapeUtil;
import com.kimleewontech.order.dto.info.OrderAdminDetailedInfo;
import com.kimleewontech.order.dto.info.OrderAdminInfo;
import com.kimleewontech.order.dto.info.OrderDailySalesInfo;
import com.kimleewontech.order.dto.info.OrderSalesInfo;
import com.kimleewontech.order.dto.info.OrderStatusInfo;
import com.kimleewontech.order.dto.info.OrderSummaryInfo;
import com.kimleewontech.order.dto.request.OrderCreateRequest;
import com.kimleewontech.order.dto.request.OrderSearchRequest;
import com.kimleewontech.order.dto.request.OrderUpdateRequest;
import com.kimleewontech.order.dto.response.OrderCancelResponse;
import com.kimleewontech.order.dto.response.OrderCreateResponse;
import com.kimleewontech.order.dto.response.OrderDetailResponse;
import com.kimleewontech.order.dto.response.OrderSummaryResponse;
import com.kimleewontech.order.dto.response.OrderUpdateResponse;
import com.kimleewontech.order.entity.Order;
import com.kimleewontech.order.entity.OrderItem;
import com.kimleewontech.order.enums.OrderPeriod;
import com.kimleewontech.order.enums.OrderSort;
import com.kimleewontech.order.enums.OrderStatus;
import com.kimleewontech.order.repository.OrderItemRepository;
import com.kimleewontech.order.repository.OrderRepository;
import com.kimleewontech.payment.service.PaymentService;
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

	private static final OrderPeriod DEFAULT_PERIOD = OrderPeriod.THREE_MONTHS;
	private static final int MAX_SEARCH_YEARS = 5;
	private static final int DEFAULT_PAGE_SIZE = 10;
	// 날짜 검색 · 매출 집계의 "하루" 기준 (DB는 UTC 저장)
	private static final ZoneId KST = ZoneId.of("Asia/Seoul");

	// 회원 주문 집계 대상 상태 (주문완료 ~ 배송완료)
	private static final List<OrderStatus> PAID_STATUSES = List.of(
		OrderStatus.ORDERED,
		OrderStatus.PREPARING,
		OrderStatus.READY_TO_SHIP,
		OrderStatus.SHIPPING,
		OrderStatus.DELIVERED
	);

	// 진행 중인 주문 상태 (결제대기 ~ 배송중)
	private static final List<OrderStatus> IN_PROGRESS_STATUSES = List.of(
		OrderStatus.PENDING_PAYMENT, OrderStatus.ORDERED, OrderStatus.PREPARING,
		OrderStatus.READY_TO_SHIP, OrderStatus.SHIPPING);

	// 배송지 변경 가능 상태 (Order.isAddressEditable()과 같은 기준)
	private static final List<OrderStatus> ADDRESS_EDITABLE_STATUSES = List.of(
		OrderStatus.PENDING_PAYMENT, OrderStatus.ORDERED, OrderStatus.PREPARING);

	private final OrderRepository orderRepository;
	private final OrderItemRepository orderItemRepository;
	private final ProductService productService;
	private final UserService userService;
	private final CartService cartService;
	private final PaymentService paymentService;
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

		// 결제 생성 (READY) → PortOne 결제창에 넘길 결제 ID
		String portonePaymentId = paymentService.createPayment(order);

		// 엔티티 -> dto
		return OrderCreateResponse.from(order, portonePaymentId);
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

		// 결제 취소 (READY -> CANCELLED)
		paymentService.cancelPayment(orderId);
	}

	/**
	 * 로그인한 회원의 주문 상세를 조회한다.
	 *
	 * <p>응답의 취소 · 환불 · 배송지 변경 가능 여부는 주문 상태로 정해진다.
	 *
	 * @param orderId 조회할 주문 ID
	 * @param member  로그인한 회원
	 * @return 주문 정보, 주문 상품 목록, 버튼 표시 여부
	 * @throws BusinessException ORDER_NOT_FOUND 없거나 다른 회원의 주문
	 */
	public OrderDetailResponse findOrder(Long orderId, AuthMember member) {
		// 본인 주문 찾기
		Order order = orderRepository.findByIdAndUser_Id(orderId, member.getMemberId())
			.orElseThrow(() -> new BusinessException(ErrorCode.ORDER_NOT_FOUND));

		// 그 주문의 상품 목록 찾기 (주문 상품은 상품 ID 순으로 고정 -> 조회할 때마다 순서가 바뀌지 않게)
		List<OrderItem> orderItems = orderItemRepository.findAllByOrder_IdOrderByProduct_IdAsc(orderId);

		return OrderDetailResponse.from(order, orderItems);
	}

	/**
	 * 로그인한 회원의 주문 목록을 페이지 단위로 조회한다.
	 *
	 * <p>상품명은 주문 당시 스냅샷이라 판매중단 · 삭제된 상품의 주문도 그대로 보인다.
	 *
	 * <p>값을 보내지 않으면 기본값
	 * <ul>
	 *   <li>기간: 최근 3개월</li>
	 *   <li>정렬: 최신순</li>
	 *   <li>페이지: 1, 개수: 10</li>
	 *   <li>검색어 · 상태: 조건 없음 (전체)</li>
	 * </ul>
	 *
	 * <p>주문 상품은 한 번에 조회해 주문별로 묶는다. (N+1 방지)
	 *
	 * @param request 검색어, 상태, 기간(period 또는 startDate · endDate), 정렬, 페이지, 개수
	 * @param member  로그인한 회원
	 * @return 주문 요약 목록과 페이지 정보 (페이지는 1부터)
	 * @throws BusinessException ORDER_PERIOD_INVALID 기간 조건이 잘못됐거나 5년 전보다 이전
	 */
	public PageResponse<OrderSummaryResponse> findOrderList(OrderSearchRequest request, AuthMember member) {

		// 기간 계산
		LocalDateTime start;
		LocalDateTime end;
		if (request.getStartDate() == null && request.getEndDate() == null) {
			// period 사용 (없으면 default_period = 3개월)
			end = LocalDateTime.now();
			OrderPeriod period = request.getPeriod() == null ? DEFAULT_PERIOD : request.getPeriod();
			start = end.minusMonths(period.getMonths());
		} else {
			validateCustomPeriod(request);
			start = toUtcStartOfDay(request.getStartDate());
			end = toUtcStartOfDay(request.getEndDate().plusDays(1));
		}

		// 페이지, 개수, 정렬 (null이면 기본값)
		int page = request.getPage() != null ? request.getPage() - 1 : 0;
		int size = request.getSize() != null ? request.getSize() : DEFAULT_PAGE_SIZE;
		OrderSort sort = request.getSort() != null ? request.getSort() : OrderSort.LATEST;

		// 조건에 맞는 내 주문을 한 페이지만큼 조회
		Page<Order> orderPage = orderRepository.findOrderList(
			member.getMemberId(),
			EscapeUtil.escapeKeyword(request.getKeyword()),
			request.getStatus(),
			start,
			end,
			PageRequest.of(page, size, sort.getSort())
		);

		// 이번 페이지 주문들의 ID만 모으기
		List<Long> orderIds = new ArrayList<>();
		for (Order order : orderPage.getContent()) {
			orderIds.add(order.getId());
		}

		// 주문 상품을 한 번에 조회 (N+1 방지)
		List<OrderItem> orderItems = orderItemRepository.findAllByOrder_IdInOrderByProduct_IdAsc(orderIds);

		// 주문 ID별로 상품 나눠 담기
		Map<Long, List<OrderItem>> orderItemMap = new HashMap<>();
		for (OrderItem orderItem : orderItems) {
			Long orderId = orderItem.getOrder().getId();
			orderItemMap.computeIfAbsent(orderId, id -> new ArrayList<>()).add(orderItem);
		}

		// 주문마다 응답 DTO로 변환 + 페이지 정보 (상품 없는 주문은 빈 목록)
		return PageResponse.from(orderPage,
			order -> OrderSummaryResponse.from(order, orderItemMap.getOrDefault(order.getId(), List.of())));
	}

	/**
	 * 로그인한 회원의 주문 배송지를 변경한다. (결제대기 · 주문완료 · 상품준비중일 때만)
	 *
	 * <p>조회 후 수정하지 않고 조건부 UPDATE 한 번으로 바꾼다.
	 * 관리자 상태 변경과 겹쳐도 변경 가능한 상태일 때만 반영되고, 다른 컬럼을 덮어쓰지 않는다.
	 *
	 * @throws BusinessException ORDER_NOT_FOUND 없거나 다른 회원의 주문
	 * @throws BusinessException ORDER_ADDRESS_NOT_EDITABLE 배송 준비가 시작된 주문
	 */
	@Transactional
	public OrderUpdateResponse updateShippingAddress(Long orderId, OrderUpdateRequest request, AuthMember member) {
		Long memberId = member.getMemberId();

		int updatedRows = orderRepository.updateShippingAddressIfEditable(
			orderId, memberId, request.getShippingAddress(), ADDRESS_EDITABLE_STATUSES, LocalDateTime.now());

		// 0건: 없거나 남의 주문이면 404, 내 주문인데 변경할 수 없는 상태면 409
		if (updatedRows == 0) {
			findMyOrder(orderId, memberId);
			throw new BusinessException(ErrorCode.ORDER_ADDRESS_NOT_EDITABLE);
		}

		// 변경된 값으로 다시 조회해서 응답
		return OrderUpdateResponse.from(findMyOrder(orderId, memberId));
	}

	/**
	 * 로그인한 회원의 결제대기 주문을 취소하고 주문 항목별 재고를 복구한다.
	 *
	 * <p>조회 후 수정하지 않고 조건부 UPDATE 한 번으로 바꾼다.
	 * 스케줄러 만료와 동시에 들어와도 먼저 바꾼 쪽만 성공해서 재고가 두 번 복구되지 않는다.
	 *
	 * @throws BusinessException ORDER_NOT_FOUND 없거나 다른 회원의 주문
	 * @throws BusinessException ORDER_NOT_CANCELLABLE 결제대기가 아닌 주문
	 */
	@Transactional
	public OrderCancelResponse cancelOrder(Long orderId, AuthMember member) {
		Long memberId = member.getMemberId();

		int updatedRows = orderRepository.cancelMyOrderIfPending(orderId, memberId, LocalDateTime.now());

		// 0건: 없거나 남의 주문이면 404, 내 주문인데 결제대기가 아니면 409
		if (updatedRows == 0) {
			findMyOrder(orderId, memberId);
			throw new BusinessException(ErrorCode.ORDER_NOT_CANCELLABLE);
		}

		// 주문 항목별 재고 복구 (상품 ID 순)
		List<OrderItem> orderItems = orderItemRepository.findAllByOrder_IdOrderByProduct_IdAsc(orderId);
		for (OrderItem orderItem : orderItems) {
			productService.restoreStock(orderItem.getProduct().getId(), orderItem.getQuantity());
		}

		// 결제 취소 (READY -> CANCELLED)
		paymentService.cancelPayment(orderId);

		// 변경된 값으로 다시 조회해서 응답
		return OrderCancelResponse.from(findMyOrder(orderId, memberId));
	}

	// 본인 주문 조회 (없거나 다른 회원의 주문이면 404)
	public Order findMyOrder(Long orderId, Long memberId) {
		return orderRepository.findByIdAndUser_Id(orderId, memberId)
			.orElseThrow(() -> new BusinessException(ErrorCode.ORDER_NOT_FOUND));
	}

	// 환불 선점: PG사 환불 전에 환불처리중으로 바꿔서, 그사이 관리자가 상태를 바꾸지 못하게 합니다.
	@Transactional
	public void requestRefund(Long orderId, OrderStatus currentStatus) {
		int updatedRows = orderRepository.updateStatusIfCurrent(orderId, currentStatus, OrderStatus.REFUND_REQUESTED,
			LocalDateTime.now());

		// 0건 = 조회했을 때 상태와 지금 DB 상태가 다르다는 뜻 (누군가 먼저 바꿈)
		// 예) 관리자가 배송준비중으로 변경함, 같은 환불 요청이 먼저 들어와 이미 환불처리중
		// → PortOne을 부르기 전에 막아서 돈이 나가지 않게 함
		if (updatedRows == 0) {
			throw new BusinessException(ErrorCode.NOT_REFUNDABLE);
		}
	}

	// 환불 되돌리기: PG사 환불이 실패하면 환불처리중 -> 원래 상태
	@Transactional
	public void cancelRefundRequest(Long orderId, OrderStatus previousStatus) {
		orderRepository.updateStatusIfCurrent(
			orderId, OrderStatus.REFUND_REQUESTED, previousStatus, LocalDateTime.now());
	}

	// 환불: PortOne 취소 성공 후 Facade가 호출
	@Transactional
	public Order refundOrder(Long orderId, Long userId) {
		// 다시 조회(락 없음)
		Order order = orderRepository.findByIdAndUser_Id(orderId, userId)
			.orElseThrow(() -> new BusinessException(ErrorCode.ORDER_NOT_FOUND));

		// 주문 항목 조회 (재고를 얼마나 돌려줄지)
		List<OrderItem> orderItems = orderItemRepository.findAllByOrder_IdOrderByProduct_IdAsc(orderId);

		// 주문 REFUNDED + refundedAt
		// 환불처리중이 아니면 NOT_REFUNDABLE
		order.refund();

		// 재고 복구
		for (OrderItem orderItem : orderItems) {
			productService.restoreStock(orderItem.getProduct().getId(), orderItem.getQuantity());
		}

		return order;
	}

	/**
	 * 직접 지정한 조회 기간(startDate · endDate)을 검증한다.
	 *
	 * <p>아래 중 하나라도 해당하면 예외
	 * <ul>
	 *   <li>period를 함께 보냄</li>
	 *   <li>시작일 · 종료일 중 하나만 보냄</li>
	 *   <li>시작일이 종료일보다 뒤</li>
	 *   <li>시작일이 5년 전보다 앞</li>
	 * </ul>
	 *
	 * @param request 주문 목록 검색 조건
	 * @throws BusinessException ORDER_PERIOD_INVALID 기간 조건이 잘못된 경우
	 */
	private void validateCustomPeriod(OrderSearchRequest request) {
		LocalDate startDate = request.getStartDate();
		LocalDate endDate = request.getEndDate();

		// null 검사를 isAfter · isBefore보다 먼저 해야 NPE가 안 남
		if (request.getPeriod() != null || startDate == null || endDate == null || startDate.isAfter(endDate)
			|| startDate.isBefore(
			LocalDate.now(KST).minusYears(MAX_SEARCH_YEARS))) {
			throw new BusinessException(ErrorCode.ORDER_PERIOD_INVALID);
		}

	}

	/**
	 * 회원에게 진행 중인 주문(결제대기 ~ 배송중)이 있는지 확인한다. (회원 탈퇴 · 관리자 회원 삭제에서 사용)
	 *
	 * @param userId 회원 ID
	 * @return 진행 중인 주문이 하나라도 있으면 true
	 */
	public boolean hasOrderInProgress(Long userId) {
		return orderRepository.existsByUserIdAndStatusIn(userId, IN_PROGRESS_STATUSES);
	}

	/**
	 * 회원별 주문 수와 결제 금액 합계를 조회한다. (관리자 회원 목록에서 사용)
	 *
	 * <ul>
	 *   <li>주문완료 · 상품준비중 · 배송준비중 · 배송중 · 배송완료 주문만 집계 (결제대기 · 주문취소 · 결제기한 만료 · 환불완료 제외)</li>
	 *   <li>한 페이지 회원 ID를 한 번에 받아 쿼리 1번으로 집계 (N+1 방지)</li>
	 *   <li>주문이 없는 회원은 Map에 넣지 않음 (호출하는 쪽에서 0으로 처리)</li>
	 * </ul>
	 *
	 * @param userIds 집계할 회원 ID 목록
	 * @return key: 회원 ID, value: 주문 수 · 결제 금액 합계
	 */
	public Map<Long, OrderSummaryInfo> findOrderSummaries(List<Long> userIds) {
		// 빈 목록이면 IN () 쿼리가 되지 않도록 바로 반환
		if (userIds == null || userIds.isEmpty()) {
			return Map.of();
		}

		List<OrderRepository.UserOrderSummary> summaries =
			orderRepository.sumOrdersByUserIds(userIds, PAID_STATUSES);

		Map<Long, OrderSummaryInfo> summaryMap = new HashMap<>();
		for (OrderRepository.UserOrderSummary summary : summaries) {
			summaryMap.put(summary.getUserId(),
				OrderSummaryInfo.of(summary.getOrderCount(), summary.getTotalPaidAmount()));
		}
		return summaryMap;
	}

	/**
	 * 관리자 주문 목록을 조회한다. (관리자 주문 목록에서 사용)
	 *
	 * <ul>
	 *   <li>주문번호 또는 회원 이메일 검색 (%, _는 글자 그대로), 상태 필터</li>
	 *   <li>keyword, status가 null이면 전체</li>
	 *   <li>다음으로 바꿀 수 있는 상태(nextStatus)를 같이 내려준다</li>
	 * </ul>
	 */
	public Page<OrderAdminInfo> findAdminOrders(String keyword, OrderStatus status, Pageable pageable) {
		return orderRepository.findAdminOrders(EscapeUtil.escapeKeyword(keyword), status, pageable)
			.map(OrderAdminInfo::from);
	}

	// 관리자 주문 상태 변경: 한 단계씩만 (주문완료 → 상품준비중 → 배송준비중 → 배송중 → 배송완료)
	// 조건부 UPDATE: 조회한 상태 그대로일 때만 변경 → 그사이 환불이 시작됐으면 409
	@Transactional
	public OrderStatusInfo updateOrderStatus(Long orderId) {
		Order order = orderRepository.findById(orderId)
			.orElseThrow(() -> new BusinessException(ErrorCode.ORDER_NOT_FOUND));

		OrderStatus current = order.getStatus();
		OrderStatus next = current.findNextStatus();
		if (next == null) {
			throw new BusinessException(ErrorCode.ORDER_STATUS_NOT_UPDATABLE);
		}

		int updatedRows = orderRepository.updateStatusIfCurrent(orderId, current, next, LocalDateTime.now());
		if (updatedRows == 0) {
			throw new BusinessException(ErrorCode.ORDER_STATUS_CHANGED);
		}

		// clearAutomatically로 1차 캐시를 비웠으니 다시 조회하면 바뀐 값
		return OrderStatusInfo.from(orderRepository.findById(orderId)
			.orElseThrow(() -> new BusinessException(ErrorCode.ORDER_NOT_FOUND)));
	}

	/**
	 * 기간 매출을 집계한다. (관리자 매출 대시보드에서 사용)
	 *
	 * <ul>
	 *   <li>결제는 paid_at, 환불은 refunded_at 기준 (결제 후 환불된 주문은 결제한 날 +, 환불한 날 −)</li>
	 *   <li>from ~ to 둘 다 포함, 한국 날짜 기준: from 0시(KST) 이상 ~ (to 다음 날) 0시(KST) 미만 (DB는 UTC라 변환해서 비교)</li>
	 *   <li>날짜별 합계는 주문이 있는 날만 (빈 날 채우기는 호출하는 쪽에서)</li>
	 * </ul>
	 */
	public OrderSalesInfo findSalesSummary(LocalDate from, LocalDate to) {
		// 1. 한국 날짜 → UTC 시각 (예: 11/1 ~ 11/30 → 10/31 15:00 이상, 11/30 15:00 미만)
		LocalDateTime start = toUtcStartOfDay(from);
		LocalDateTime end = toUtcStartOfDay(to.plusDays(1));

		// 2. 기간 합계
		OrderRepository.SalesTotal paid = orderRepository.sumPaid(start, end);
		OrderRepository.SalesTotal refunded = orderRepository.sumRefunded(start, end);

		// 3. 날짜별 합계 (결제 날과 환불 날이 달라서 날짜로 합침)
		List<OrderDailySalesInfo> daily = mergeDailySales(
			orderRepository.sumPaidByDate(start, end),
			orderRepository.sumRefundedByDate(start, end));

		return OrderSalesInfo.of(paid.getTotalAmount(), refunded.getTotalAmount(),
			paid.getOrderCount(), refunded.getOrderCount(), daily);
	}

	// 결제 날짜별 목록과 환불 날짜별 목록을 날짜 기준으로 합칩니다.
	// 같은 날짜는 한 줄로 합치고, 한쪽에만 있는 날은 없는 값을 0으로 채웁니다. (날짜 순 정렬)
	private List<OrderDailySalesInfo> mergeDailySales(List<OrderRepository.DailySalesTotal> paidByDate,
		List<OrderRepository.DailySalesTotal> refundedByDate) {
		// TreeMap은 날짜(키) 순서로 정렬해서 보관
		Map<LocalDate, long[]> byDate = new TreeMap<>();

		// [0] 결제 금액, [1] 환불 금액, [2] 결제된 주문 수
		for (OrderRepository.DailySalesTotal paid : paidByDate) {
			long[] values = byDate.computeIfAbsent(paid.getSalesDate(), date -> new long[3]);
			values[0] = paid.getTotalAmount();
			values[2] = paid.getOrderCount();
		}
		for (OrderRepository.DailySalesTotal refunded : refundedByDate) {
			long[] values = byDate.computeIfAbsent(refunded.getSalesDate(), date -> new long[3]);
			values[1] = refunded.getTotalAmount();
		}

		List<OrderDailySalesInfo> daily = new ArrayList<>();
		for (Map.Entry<LocalDate, long[]> entry : byDate.entrySet()) {
			long[] values = entry.getValue();
			daily.add(OrderDailySalesInfo.of(entry.getKey(), values[0], values[1], values[2]));
		}
		return daily;
	}

	// 한국 날짜의 0시 → UTC 시각 (예: 12/4 → 12/3 15:00)
	private LocalDateTime toUtcStartOfDay(LocalDate kstDate) {
		return kstDate.atStartOfDay(KST).withZoneSameInstant(ZoneOffset.UTC).toLocalDateTime();
	}

	/**
	 * 결제대기 주문을 주문완료로 변경한다. (결제 확인 · 웹훅에서 호출)
	 *
	 * @param orderId 주문완료 처리할 주문 ID
	 * @param paidAt  PortOne이 알려 준 결제 시각
	 * @return 1이면 변경 성공, 0이면 이미 처리됐거나 결제대기가 아닌 주문
	 */
	@Transactional
	public int completeOrderIfPending(Long orderId, LocalDateTime paidAt) {
		return orderRepository.completeIfPending(orderId, paidAt, LocalDateTime.now());
	}

	// 관리자 주문 상세에서 사용
	public OrderAdminDetailedInfo findAdminOrderDetail(Long orderId) {
		Order order = orderRepository.findById(orderId)
			.orElseThrow(() -> new BusinessException(ErrorCode.ORDER_NOT_FOUND));

		List<OrderItem> orderItems = orderItemRepository.findAllByOrder_IdOrderByProduct_IdAsc(orderId);

		return OrderAdminDetailedInfo.from(order, orderItems);
	}
}
