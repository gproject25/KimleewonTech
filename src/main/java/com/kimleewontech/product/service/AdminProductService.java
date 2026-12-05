package com.kimleewontech.product.service;

import java.time.LocalDateTime;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.AuditorAware;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import com.kimleewontech.admin.entity.Admin;
import com.kimleewontech.admin.service.AdminService;
import com.kimleewontech.cart.service.CartService;
import com.kimleewontech.common.exception.BusinessException;
import com.kimleewontech.common.exception.ErrorCode;
import com.kimleewontech.common.response.PageResponse;
import com.kimleewontech.common.storage.ImageStorage;
import com.kimleewontech.common.util.EscapeUtil;
import com.kimleewontech.product.dto.request.ProductAdminPageRequest;
import com.kimleewontech.product.dto.request.ProductCreateRequest;
import com.kimleewontech.product.dto.request.ProductStatusUpdateRequest;
import com.kimleewontech.product.dto.request.ProductStockUpdateRequest;
import com.kimleewontech.product.dto.request.ProductUpdateRequest;
import com.kimleewontech.product.dto.response.ProductAdminPageResponse;
import com.kimleewontech.product.dto.response.ProductCreateResponse;
import com.kimleewontech.product.dto.response.ProductStatusUpdateResponse;
import com.kimleewontech.product.dto.response.ProductStockUpdateResponse;
import com.kimleewontech.product.dto.response.ProductUpdateResponse;
import com.kimleewontech.product.entity.Product;
import com.kimleewontech.product.enums.ProductStatus;
import com.kimleewontech.product.listener.ProductImageReplacedEvent;
import com.kimleewontech.product.repository.ProductRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminProductService {

	// 속성
	private final ProductRepository productRepository;
	private final AdminService adminService;
	private final CartService cartService;
	private final ImageStorage imageStorage;
	private final TransactionTemplate transactionTemplate;
	private final ApplicationEventPublisher eventPublisher;
	private final AuditorAware<Long> auditorAware;

	// 기능 : 관리자 상품 등록 (이미지 선택)
	@Transactional(propagation = Propagation.NOT_SUPPORTED)
	public ProductCreateResponse createProduct(Long userId, ProductCreateRequest request) {
		// 이미지가 있으면 먼저 업로드 (트랜잭션 밖)
		String imageUrl = request.hasFile() ? imageStorage.upload(request.getImageFile()) : null;

		// 짧은 트랜잭션으로 상품 저장
		try {
			return transactionTemplate.execute(status -> {
				// 상품을 등록하는 관리자 조회
				Admin admin = adminService.findAdmin(userId);

				// 상품 객체 생성
				Product product = Product.create(
					admin,
					request.getName(),
					request.getPrice(),
					request.getStock(),
					request.getStatus(),
					request.getDescription(),
					imageUrl
				);

				// 상품 DB 저장 후 응답 DTO로 변환하여 반환
				return ProductCreateResponse.from(productRepository.save(product));
			});
		} catch (RuntimeException e) {
			// 상품 저장 실패 → 방금 올린 이미지 정리 (실패해도 로그만 남기고 원래 예외를 그대로 던짐)
			if (imageUrl != null) {
				imageStorage.delete(imageUrl);
			}
			throw e;
		}
	}

	// 기능 : 관리자 상품 정보 수정
	@Transactional(propagation = Propagation.NOT_SUPPORTED)
	public ProductUpdateResponse updateProduct(Long productId, ProductUpdateRequest request) {
		// 상품 정보 수정 시 재고 변경 요청 차단
		if (request.getStock() != null) {
			throw new BusinessException(ErrorCode.STOCK_NOT_ALLOWED);
		}

		// 없는 상품이면 업로드 전에 예외 (S3에 파일이 남지 않도록)
		findProduct(productId);

		// 새 이미지가 있으면 먼저 업로드 (트랜잭션 밖)
		String newImageUrl = request.hasFile() ? imageStorage.upload(request.getImageFile()) : null;

		// 짧은 트랜잭션으로 DB 갱신
		try {
			return transactionTemplate.execute(status -> {
				Product product = findProduct(productId);

				// 전달받은 상품 정보만 변경
				product.updateProduct(
					request.getName(),
					request.getPrice(),
					request.getDescription()
				);

				// 이미지 교체 + 커밋 후 기존 이미지 삭제
				if (newImageUrl != null) {
					String oldImageUrl = product.getImageUrl();
					product.updateImageUrl(newImageUrl);
					if (oldImageUrl != null) {
						eventPublisher.publishEvent(new ProductImageReplacedEvent(oldImageUrl));
					}
				}

				// 변경된 상품 정보를 응답 DTO로 변환하여 반환
				return ProductUpdateResponse.from(product);
			});
		} catch (RuntimeException e) {
			// DB 반영 실패  -> 방금 올린 이미지 정리
			if (newImageUrl != null) {
				imageStorage.delete(newImageUrl);
			}
			throw e;
		}
	}

	// 기능 : 관리자 상품 상태 변경 및 장바구니 정리
	@Transactional
	public ProductStatusUpdateResponse updateStatus(Long productId, ProductStatusUpdateRequest request) {
		// 상품 상태를 변경하는 회원 ID 조회
		Long updatedBy = auditorAware.getCurrentAuditor().orElse(null);

		// 조건부 UPDATE로 상품 상태 변경
		int updatedRows = productRepository.updateStatus(
			productId, request.getStatus().name(), LocalDateTime.now(), updatedBy);

		// 상품이 존재하지 않거나 삭제된 경우 예외 처리
		if (updatedRows == 0) {
			throw new BusinessException(ErrorCode.PRODUCT_NOT_FOUND);
		}

		// 변경된 상품 정보 조회
		Product product = findProduct(productId);

		// 판매 중단 상품은 모든 장바구니에서 제거
		if (product.getStatus() == ProductStatus.DISCONTINUED) {
			cartService.clearCartByProduct(productId);
		}

		// 변경된 상품 정보 반환
		return ProductStatusUpdateResponse.from(product);
	}

	// 기능 : 관리자 상품 재고 변경
	@Transactional
	public ProductStockUpdateResponse updateStock(Long productId, ProductStockUpdateRequest request) {
		// 삭제되지 않은 상품 조회 및 존재하지 않을 경우 예외 처리
		Product product = findProduct(productId);

		// 상품 재고 및 판매 상태 변경
		product.updateStock(request.getStock());

		// 변경된 상품 정보를 응답 DTO로 변환하여 반환
		return ProductStockUpdateResponse.from(product);
	}

	// 기능 : 관리자 상품 목록 조회 (검색 정렬 페이징)
	public PageResponse<ProductAdminPageResponse> findAdminProducts(ProductAdminPageRequest request) {
		// 페이징 및 정렬 조건 가져오기
		Pageable pageable = request.toPageable();

		// 상품명 검색어 특수문자 처리
		String keyword = EscapeUtil.escapeKeyword(request.getKeyword());

		// 검색 조건에 따른 상품 목록 조회
		Page<Product> products = productRepository.searchAdminProducts(
			pageable,
			keyword,
			request.getStockLte(),
			request.getStatus()
		);

		// 조회한 상품을 응답 DTO로 변환하여 페이징 정보와 함께 반환
		return PageResponse.from(products, ProductAdminPageResponse::from);
	}

	// 기능 : 관리자 상품 삭제
	@Transactional
	public void deleteProduct(Long productId, Long memberId) {
		// soft delete
		Product product = findProduct(productId);

		// deleted_at, deleted_by 기록
		product.softDelete(memberId);

		//삭제된 상품은 모든 장바구니에서 제거
		cartService.clearCartByProduct(productId);
	}

	// 삭제되지 않은 상품 조회 (없거나 삭제됨 → PRODUCT_NOT_FOUND)
	private Product findProduct(Long productId) {
		return productRepository.findByIdAndDeletedAtIsNull(productId)
			.orElseThrow(() -> new BusinessException(ErrorCode.PRODUCT_NOT_FOUND));
	}
}
