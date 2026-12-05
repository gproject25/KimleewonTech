package com.kimleewontech.product.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.kimleewontech.product.dto.response.ProductCustomerPageResponse;
import com.kimleewontech.product.entity.Product;
import com.kimleewontech.product.enums.ProductStatus;

public interface ProductRepository extends JpaRepository<Product, Long> {

	// 관리자 상품 상태 변경 조건부 UPDATE
	@Modifying
	@Query(value = "UPDATE products SET status = CASE "
		+ " WHEN :status = 'ON_SALE' AND stock = 0 "
		+ " THEN 'SOLDOUT' "
		+ " ELSE :status "
		+ " END, "
		+ "updated_at = :now, "
		+ "updated_by = COALESCE(:updatedBy, updated_by) "
		+ " WHERE id = :productId "
		+ " AND deleted_at IS NULL", nativeQuery = true)
	int updateStatus(
		@Param("productId") Long productId,
		@Param("status") String status,
		@Param("now") LocalDateTime now,
		@Param("updatedBy") Long updatedBy
	);

	// 주문 생성 시 조건부 UPDATE로 상품 재고 차감
	@Modifying
	@Query("UPDATE Product p SET p.stock = p.stock - :quantity WHERE p.id = :productId "
		+ "AND p.stock >= :quantity "
		+ "AND p.status = com.kimleewontech.product.enums.ProductStatus.ON_SALE "
		+ "AND p.deletedAt IS NULL")
	int deductStock(@Param("productId") Long productId, @Param("quantity") Integer quantity);

	// 재고가 0인 판매 중 상품들을 품절 상태로 변경
	@Modifying
	@Query("UPDATE Product p SET p.status = com.kimleewontech.product.enums.ProductStatus.SOLDOUT "
		+ "WHERE p.id IN :productIds "
		+ "AND p.stock = 0 "
		+ "AND p.status = com.kimleewontech.product.enums.ProductStatus.ON_SALE "
		+ "AND p.deletedAt IS NULL")
	int markAsSoldOut(@Param("productIds") List<Long> productIds);

	// 주문 취소 및 환불 시 재고 복구
	@Modifying
	@Query("UPDATE Product p SET p.stock = p.stock + :quantity "
		+ "WHERE p.id = :productId")
	int restoreStock(@Param("productId") Long productId, @Param("quantity") Integer quantity);

	// 재고가 복구된 품절 상품을 판매 중 상태로 변경
	@Modifying
	@Query("UPDATE Product p SET p.status = com.kimleewontech.product.enums.ProductStatus.ON_SALE "
		+ "WHERE p.id = :productId "
		+ "AND p.stock > 0 "
		+ "AND p.status = com.kimleewontech.product.enums.ProductStatus.SOLDOUT "
		+ "AND p.deletedAt IS NULL")
	int markAsOnSale(@Param("productId") Long productId);

	// 주문 스냅샷용 상품 정보 조회
	@Query("SELECT p FROM Product p WHERE p.id IN :productIds "
		+ "AND p.deletedAt IS NULL")
	List<Product> findOrderProducts(@Param("productIds") List<Long> productIds);

	// 삭제되지 않은 상품의 존재 여부 확인
	boolean existsByIdAndDeletedAtIsNull(Long productId);

	// 삭제되지 않은 상품 단건 조회
	Optional<Product> findByIdAndDeletedAtIsNull(Long productId);

	// 고객 상품 목록 조회: 삭제 · 판매 중단 제외, 목록에 필요한 컬럼만 DTO로 조회
	@Query("""
			SELECT new com.kimleewontech.product.dto.response.ProductCustomerPageResponse(
				p.id,
				p.name,
				p.price,
				p.imageUrl,
				CASE WHEN p.status = com.kimleewontech.product.enums.ProductStatus.SOLDOUT THEN true ELSE false END
			)
			FROM Product p
			WHERE p.deletedAt IS NULL
			    AND p.status IN (com.kimleewontech.product.enums.ProductStatus.ON_SALE,
		                      		 com.kimleewontech.product.enums.ProductStatus.SOLDOUT)
			  AND (:keyword IS NULL OR p.name LIKE CONCAT('%', :keyword, '%') ESCAPE '\\')
		""")
	Page<ProductCustomerPageResponse> searchProducts(Pageable pageable, @Param("keyword") String keyword);

	// 관리자 상품 목록 조회
	@Query("SELECT p FROM Product p WHERE p.deletedAt IS NULL "
		+ "AND (:keyword IS NULL OR p.name LIKE CONCAT('%', :keyword, '%') ESCAPE '\\') "
		+ "AND (:stockLte IS NULL OR p.stock <= :stockLte) "
		+ "AND (:status IS NULL OR p.status = :status)")
	Page<Product> searchAdminProducts(
		Pageable pageable,
		@Param("keyword") String keyword,
		@Param("stockLte") Integer stockLte,
		@Param("status") ProductStatus status
	);
}