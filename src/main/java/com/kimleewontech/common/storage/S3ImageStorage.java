package com.kimleewontech.common.storage;

import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import com.kimleewontech.common.exception.BusinessException;
import com.kimleewontech.common.exception.ErrorCode;

import io.awspring.cloud.s3.ObjectMetadata;
import io.awspring.cloud.s3.S3Exception;
import io.awspring.cloud.s3.S3Template;
import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.core.exception.SdkException;

/**
 * 운영: S3의 products/uploads/ 아래에 상품 이미지를 저장하고 CloudFront URL을 반환
 * <p>
 * 파일 이름은 클라이언트 값을 쓰지 않고 UUID + content type 기준
 * 삭제는 products/uploads/ 아래 이미지만
 *
 */
@Slf4j
@Component
@Profile("prod")
public class S3ImageStorage implements ImageStorage {

	private static final String UPLOAD_PREFIX = "products/uploads/";

	// 허용 content type -> 확장자 (형식 검증은 ProductImageUploadRequest에서 먼저 처리)
	private static final Map<String, String> EXTENSIONS = Map.of(
		"image/jpeg", "jpg",
		"image/png", "png",
		"image/webp", "webp"
	);

	private final S3Template s3Template;
	private final String bucket;
	private final String baseUrl;

	public S3ImageStorage(
		S3Template s3Template,
		@Value("${storage.bucket}") String bucket,
		@Value("${storage.base-url}") String baseUrl) {
		this.s3Template = s3Template;
		this.bucket = bucket;
		this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
	}

	@Override
	public String upload(MultipartFile file) {
		String extension = EXTENSIONS.get(file.getContentType());
		if (extension == null) {
			throw new BusinessException(ErrorCode.INVALID_INPUT); // DTO 검증을 거치지 않은 호출 방어
		}

		String key = UPLOAD_PREFIX + UUID.randomUUID() + "." + extension;
		ObjectMetadata metadata = ObjectMetadata.builder()
			.contentType(file.getContentType()) // CloudFront가 이미지로 응답하도록 (없으면 다운로드됨)
			.build();

		try (InputStream inputStream = file.getInputStream()) {
			s3Template.upload(bucket, key, inputStream, metadata);
		} catch (IOException | S3Exception | SdkException e) {
			log.error("S3 이미지 업로드 실패 key={}", key, e);
			throw new BusinessException(ErrorCode.IMAGE_UPLOAD_FAILED);
		}

		return baseUrl + "/" + key;
	}

	@Override
	public void delete(String imageUrl) {
		String key = toUploadedKey(imageUrl);
		if (key == null) {
			return; // 시드 이미지 · 외부 URL은 삭제하지 않음
		}

		try {
			s3Template.deleteObject(bucket, key);
		} catch (S3Exception | SdkException e) {
			// 사용자 요청에는 영향 없음, S3에 파일만 남음
			log.warn("S3 이미지 삭제 실패 key={}", key, e);
		}
	}

	// 업로드 API로 올린 이미지 URL이면 S3 key, 아니면 null
	private String toUploadedKey(String imageUrl) {
		String uploadUrlPrefix = baseUrl + "/" + UPLOAD_PREFIX;
		if (imageUrl == null || !imageUrl.startsWith(uploadUrlPrefix)) {
			return null;
		}
		return imageUrl.substring(baseUrl.length() + 1);
	}
}