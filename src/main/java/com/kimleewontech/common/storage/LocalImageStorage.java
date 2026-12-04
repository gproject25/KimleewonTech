package com.kimleewontech.common.storage;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import lombok.extern.slf4j.Slf4j;

/**
 * 로컬 -> 테스트용: S3 없이 업로드 흐름만 확인할 수 있도록 파일을 저장하지 않음
 * 업로드: 파일은 버리고 기존 시드 이미지 URL을 반환 (화면에서 이미지가 보이도록)
 *
 */
@Slf4j
@Component
@Profile("!prod")
public class LocalImageStorage implements ImageStorage {

	// CloudFront로 공개된 시드 이미지 (로컬 브라우저에서도 보임)
	private static final String PLACEHOLDER_URL = "https://images.kimleewontech.click/products/testS3.png";

	@Override
	public String upload(MultipartFile file) {
		log.info("[로컬] 이미지 업로드 생략, 고정 URL 반환 fileName={}, size={}",
			file.getOriginalFilename(), file.getSize());
		return PLACEHOLDER_URL;
	}

	@Override
	public void delete(String imageUrl) {
		log.info("[로컬] 이미지 삭제 생략 imageUrl={}", imageUrl);
	}
}