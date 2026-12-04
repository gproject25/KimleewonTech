package com.kimleewontech.common.storage;

import org.springframework.web.multipart.MultipartFile;

/**
 * 상품 이미지 저장소.
 * prod: S3에 업로드하고 CloudFront URL 반환
 * local: 저장하지 않고 고정 이미지 URL 반환
 */
public interface ImageStorage {
	/**
	 * 이미지를 저장하고 상품 imageUrl에 그대로 넣을 수 있는 전체 URL을 반환
	 *
	 * @param file 업로드할 이미지 파일
	 * @return 이미지 URL (예: https://images.kimleewontech.click/products/{uuid}.png)
	 */
	String upload(MultipartFile file);

	/**
	 * 업로드 API로 올린 이미지를 삭제
	 * - 상품 이미지 교체 후 기존 이미지 정리
	 * - DB 반영 실패 시 방금 올린 이미지 정리
	 */
	void delete(String imageUrl);
}
