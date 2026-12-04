package com.kimleewontech.cart.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.kimleewontech.cart.entity.CartItem;

// cart_items 테이블 조회 및 저장
public interface CartItemRepository extends JpaRepository<CartItem, Long> {

	// 장바구니 항목 + 상품 정보를 쿼리 한 번으로 조회 (N+1 방지), 담은 순서대로
	// 특정 장바구니ID(cartId)에 담긴 모든 장바구니 항목과 연결된 상품(Product) 정보를 한번에 조회
	@Query("select ci from CartItem ci join fetch ci.product where ci.cart.id = :cartId order by ci.id asc")
	List<CartItem> findAllWithProductByCartId(@Param("cartId") Long cartId);

	// 같은 장바구니에 같은 상품이 이미 담겨있는지 조회(UK(cart_id, product_id)라 최대 1개)
	Optional<CartItem> findByCartIdAndProductId(Long cartId, Long productId);

	// 내 장바구니에 속한 항목만 조회
	// 없거나 남의 항목이면 Optional.empty -> Service에서 404
	Optional<CartItem> findByIdAndCartUserId(Long cartItemId, Long userId);

	// 장바구니 하나의 항목을 쿼리 한 번으로 전부 실제 삭제
	// @Modifying: 조회가 아니라 변경(삭제)" 라는 표시 없으면 에러 발생
	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query("delete from CartItem ci where ci.cart.id = :cartId")
	int deleteAllByCartId(@Param("cartId") Long cartId);

	// 특정 상품이 담긴 항목을 모든 장바구니에서 쿼리 한 번으로 실제 삭제
	// 상품 삭제 & 판매 중단용
	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query("delete from CartItem ci where ci.product.id = :productId")
	int deleteAllByProductId(@Param("productId") Long productId);

	// 요청한 항목 중 이 회원 장바구니에 있는 것만 조회 (남의 항목은 결과에서 빠짐)
	@Query("select ci from CartItem ci where ci.id in :cartItemIds and ci.cart.user.id = :userId")
	List<CartItem> findAllByIdInAndUserId(@Param("cartItemIds") List<Long> cartItemIds, @Param("userId") Long userId);

	// 벌크 삭제 후 실제로 지워진 행 수 반환
	@Modifying(clearAutomatically = true)
	@Query("delete from CartItem ci where ci.id in :cartItemIds")
	int deleteAllByIdIn(@Param("cartItemIds") List<Long> cartItemIds);
}
