package com.kimleewontech.order.repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.kimleewontech.order.entity.Order;
import com.kimleewontech.order.enums.OrderStatus;

public interface OrderRepository extends JpaRepository<Order, Long> {

	// 본인 주문만 조회 (다른 사람 주문이면 빈 값)
	Optional<Order> findByIdAndUser_Id(Long orderId, Long userId);

	/**
	 * 본인 주문이 결제대기일 때만 주문취소(CANCELLED)로 변경한다. (고객 주문 취소)
	 *
	 * <ul>
	 *   <li>스케줄러 만료와 동시에 들어와도 먼저 바꾼 쪽만 성공한다. (재고가 두 번 복구되지 않음)</li>
	 *   <li>벌크 UPDATE는 JPA Auditing을 거치지 않으므로 updatedAt을 직접 갱신한다.</li>
	 * </ul>
	 *
	 * @return 1이면 취소 성공, 0이면 없거나 남의 주문이거나 결제대기가 아닌 주문
	 */
	@Modifying(clearAutomatically = true)
	@Query("UPDATE Order o SET o.status = com.kimleewontech.order.enums.OrderStatus.CANCELLED, "
		+ "o.cancelledAt = :now, o.updatedAt = :now "
		+ "WHERE o.id = :orderId AND o.user.id = :userId "
		+ "AND o.status = com.kimleewontech.order.enums.OrderStatus.PENDING_PAYMENT")
	int cancelMyOrderIfPending(@Param("orderId") Long orderId, @Param("userId") Long userId,
		@Param("now") LocalDateTime now);

	/**
	 * 본인 주문이 배송지 변경 가능 상태일 때만 배송지를 변경한다.
	 *
	 * <ul>
	 *   <li>관리자 상태 변경과 겹쳐도 상태 조건을 만족할 때만 변경된다.</li>
	 *   <li>배송지 컬럼만 바꾸므로 다른 컬럼(상태 등)을 덮어쓰지 않는다.</li>
	 * </ul>
	 *
	 * @return 1이면 변경 성공, 0이면 없거나 남의 주문이거나 변경할 수 없는 상태
	 */
	@Modifying(clearAutomatically = true)
	@Query("UPDATE Order o SET o.shippingAddress = :shippingAddress, o.updatedAt = :now "
		+ "WHERE o.id = :orderId AND o.user.id = :userId AND o.status IN :statuses")
	int updateShippingAddressIfEditable(@Param("orderId") Long orderId, @Param("userId") Long userId,
		@Param("shippingAddress") String shippingAddress, @Param("statuses") Collection<OrderStatus> statuses,
		@Param("now") LocalDateTime now);

	/**
	 * 본인 주문 목록을 기간 · 상태 · 상품명으로 검색한다. (status, keyword가 null이면 조건 제외)
	 *
	 * <p>상품명은 주문 당시 이름(스냅샷)으로 검색 → 삭제된 상품의 주문도 검색된다.
	 *
	 * @param keyword  %, _ 가 이스케이프된 검색어
	 * @param start    조회 시작 시각 (포함)
	 * @param end      조회 끝 시각 (미포함)
	 * @param pageable 페이지, 개수, 정렬
	 */
	@Query("""
		SELECT o FROM Order o
		WHERE o.user.id = :userId
		  AND o.createdAt >= :start AND o.createdAt < :end
		  AND (:status IS NULL OR o.status = :status)
		  AND (:keyword IS NULL OR EXISTS (
		      SELECT 1 FROM OrderItem oi
		      WHERE oi.order = o AND oi.productName LIKE CONCAT('%', :keyword, '%') ESCAPE '\\'))
		""")
	Page<Order> findOrderList(@Param("userId") Long userId,
		@Param("keyword") String keyword,
		@Param("status") OrderStatus status,
		@Param("start") LocalDateTime start,
		@Param("end") LocalDateTime end,
		Pageable pageable);

	// 결제대기 상태로 기준 시각보다 먼저 만들어진 주문 ID 목록 (스케줄러 만료 대상)
	@Query("SELECT o.id FROM Order o "
		+ "WHERE o.status = com.kimleewontech.order.enums.OrderStatus.PENDING_PAYMENT "
		+ "AND o.createdAt < :expiredBefore")
	List<Long> findExpiredPendingOrderIds(@Param("expiredBefore") LocalDateTime expiredBefore);

	/**
	 * 결제대기일 때만 주문완료(ORDERED)로 변경하고 결제 시각을 기록한다. (결제 확인 · 웹훅)
	 *
	 * <ul>
	 *   <li>결제 확인과 웹훅이 동시에 들어와도 먼저 바꾼 쪽만 성공한다.</li>
	 *   <li>스케줄러 만료(EXPIRED)와 겹쳐도 먼저 바꾼 쪽만 성공한다.</li>
	 * </ul>
	 *
	 * @param orderId 주문완료 처리할 주문 ID
	 * @param paidAt  PortOne이 알려 준 결제 시각
	 * @param now     변경 시각 (updatedAt에 기록)
	 * @return 1이면 주문완료로 변경 성공, 0이면 이미 처리됐거나 결제대기가 아닌 주문
	 */
	@Modifying(clearAutomatically = true)
	@Query("UPDATE Order o SET o.status = com.kimleewontech.order.enums.OrderStatus.ORDERED, "
		+ "o.paidAt = :paidAt, o.updatedAt = :now "
		+ "WHERE o.id = :orderId "
		+ "AND o.status = com.kimleewontech.order.enums.OrderStatus.PENDING_PAYMENT")
	int completeIfPending(@Param("orderId") Long orderId, @Param("paidAt") LocalDateTime paidAt,
		@Param("now") LocalDateTime now);

	/**
	 * 결제대기일 때만 결제기한 만료(EXPIRED)로 변경한다. (이름의 cancel은 메서드 네이밍 규칙을 따른 것)
	 *
	 * <ul>
	 *   <li>결제 확인과 동시에 들어와도 먼저 바꾼 쪽만 성공한다.</li>
	 *   <li>벌크 UPDATE는 JPA Auditing을 거치지 않으므로 updatedAt을 직접 갱신한다.</li>
	 * </ul>
	 *
	 * @param orderId 만료 처리할 주문 ID
	 * @param now     만료 처리 시각 (cancelledAt, updatedAt에 기록)
	 * @return 1이면 EXPIRED로 변경 성공, 0이면 이미 결제됐거나 만료된 주문
	 */
	@Modifying
	@Query("UPDATE Order o SET o.status = com.kimleewontech.order.enums.OrderStatus.EXPIRED, "
		+ "o.cancelledAt = :now, o.updatedAt = :now "
		+ "WHERE o.id = :orderId "
		+ "AND o.status = com.kimleewontech.order.enums.OrderStatus.PENDING_PAYMENT")
	int cancelIfPending(@Param("orderId") Long orderId, @Param("now") LocalDateTime now);

	/**
	 * 주문 상태가 current일 때만 next로 바꾼다. (관리자 상태 변경 · 환불 선점 · 선점 되돌리기)
	 *
	 * <ul>
	 *   <li>환불과 관리자 상태 변경이 동시에 들어와도 먼저 바꾼 쪽만 성공한다.</li>
	 *   <li>벌크 UPDATE는 JPA Auditing을 거치지 않으므로 updatedAt을 직접 갱신한다.</li>
	 * </ul>
	 *
	 * @return 1이면 변경 성공, 0이면 그사이 다른 처리로 상태가 바뀐 주문
	 */
	@Modifying(clearAutomatically = true)
	@Query("UPDATE Order o SET o.status = :next, o.updatedAt = :now "
		+ "WHERE o.id = :orderId AND o.status = :current")
	int updateStatusIfCurrent(@Param("orderId") Long orderId, @Param("current") OrderStatus current,
		@Param("next") OrderStatus next, @Param("now") LocalDateTime now);

	// 회원에게 주어진 상태 중 하나인 주문이 있는지
	boolean existsByUserIdAndStatusIn(Long userId, Collection<OrderStatus> statuses);

	/**
	 * 회원별 주문 수와 결제 금액 합계를 한 번에 집계한다. (GROUP BY 1번, N+1 방지)
	 *
	 * <p>주문이 없는 회원은 결과에 나오지 않는다.
	 *
	 * @param userIds  집계할 회원 ID 목록 (비어 있으면 안 됨)
	 * @param statuses 집계할 주문 상태
	 */
	@Query("SELECT o.user.id AS userId, COUNT(o) AS orderCount, COALESCE(SUM(o.totalAmount), 0) AS totalPaidAmount "
		+ "FROM Order o "
		+ "WHERE o.user.id IN :userIds AND o.status IN :statuses "
		+ "GROUP BY o.user.id")
	List<UserOrderSummary> sumOrdersByUserIds(@Param("userIds") Collection<Long> userIds,
		@Param("statuses") Collection<OrderStatus> statuses);

	/**
	 * 관리자 주문 목록: 전체 주문을 검색한다. (keyword, status가 null이면 조건 제외)
	 *
	 * <p>회원 이메일을 같이 보여주므로 JOIN FETCH로 회원을 한 번에 가져온다. (N+1 방지)
	 *
	 * @param keyword  %, _ 가 이스케이프된 검색어 (주문번호 또는 회원 이메일)
	 * @param status   주문 상태
	 * @param pageable 페이지, 개수, 정렬
	 */
	@Query(value = """
		SELECT o FROM Order o
		JOIN FETCH o.user u
		WHERE (:status IS NULL OR o.status = :status)
		  AND (:keyword IS NULL
		       OR o.orderNumber LIKE CONCAT('%', :keyword, '%') ESCAPE '\\'
		       OR u.email LIKE CONCAT('%', :keyword, '%') ESCAPE '\\')
		""",
		countQuery = """
			SELECT COUNT(o) FROM Order o
			JOIN o.user u
			WHERE (:status IS NULL OR o.status = :status)
			  AND (:keyword IS NULL
			       OR o.orderNumber LIKE CONCAT('%', :keyword, '%') ESCAPE '\\'
			       OR u.email LIKE CONCAT('%', :keyword, '%') ESCAPE '\\')
			""")
	Page<Order> findAdminOrders(@Param("keyword") String keyword,
		@Param("status") OrderStatus status,
		Pageable pageable);

	/**
	 * 매출 대시보드: 기간 결제 합계 (paid_at 기준, start 이상 end 미만)
	 *
	 * <p>결제대기 · 취소 · 만료 주문은 paid_at이 없어서 자동으로 빠진다.
	 */
	@Query("""
		SELECT COALESCE(SUM(o.totalAmount), 0) AS totalAmount, COUNT(o) AS orderCount
		FROM Order o
		WHERE o.paidAt >= :start AND o.paidAt < :end
		""")
	SalesTotal sumPaid(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

	// 매출 대시보드: 기간 환불 합계 (refunded_at 기준, start 이상 end 미만)
	@Query("""
		SELECT COALESCE(SUM(o.totalAmount), 0) AS totalAmount, COUNT(o) AS orderCount
		FROM Order o
		WHERE o.refundedAt >= :start AND o.refundedAt < :end
		""")
	SalesTotal sumRefunded(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

	// 매출 대시보드: 날짜별 결제 합계 (한국 날짜 기준, 결제가 있는 날만, 날짜 순)
	// DB는 UTC라서 +9시간(KST)으로 바꾼 뒤 날짜로 묶는다
	@Query("""
		SELECT CAST(FUNCTION('CONVERT_TZ', o.paidAt, '+00:00', '+09:00') AS LocalDate) AS salesDate,
		       SUM(o.totalAmount) AS totalAmount, COUNT(o) AS orderCount
		FROM Order o
		WHERE o.paidAt >= :start AND o.paidAt < :end
		GROUP BY CAST(FUNCTION('CONVERT_TZ', o.paidAt, '+00:00', '+09:00') AS LocalDate)
		ORDER BY CAST(FUNCTION('CONVERT_TZ', o.paidAt, '+00:00', '+09:00') AS LocalDate)
		""")
	List<DailySalesTotal> sumPaidByDate(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

	// 매출 대시보드: 날짜별 환불 합계 (한국 날짜 기준, 환불이 있는 날만, 날짜 순)
	// DB는 UTC라서 +9시간(KST)으로 바꾼 뒤 날짜로 묶는다
	@Query("""
		SELECT CAST(FUNCTION('CONVERT_TZ', o.refundedAt, '+00:00', '+09:00') AS LocalDate) AS salesDate,
		       SUM(o.totalAmount) AS totalAmount, COUNT(o) AS orderCount
		FROM Order o
		WHERE o.refundedAt >= :start AND o.refundedAt < :end
		GROUP BY CAST(FUNCTION('CONVERT_TZ', o.refundedAt, '+00:00', '+09:00') AS LocalDate)
		ORDER BY CAST(FUNCTION('CONVERT_TZ', o.refundedAt, '+00:00', '+09:00') AS LocalDate)
		""")
	List<DailySalesTotal> sumRefundedByDate(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

	// 회원별 주문 집계 한 줄 (sumOrdersByUserIds 결과)
	interface UserOrderSummary {
		Long getUserId();

		Long getOrderCount();

		Long getTotalPaidAmount();
	}

	// 기간 합계 쿼리의 결과 (기간 전체를 더한 값, 항상 1행)
	interface SalesTotal {
		Long getTotalAmount();

		Long getOrderCount();
	}

	// 날짜별 합계 쿼리의 결과 중 하루치 (날짜마다 1행)
	interface DailySalesTotal {
		LocalDate getSalesDate();

		Long getTotalAmount();

		Long getOrderCount();
	}
}