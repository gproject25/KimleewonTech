package com.kimleewontech.product.dto.request;

import java.util.Set;

import org.springframework.web.multipart.MultipartFile;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// multipart(@ModelAttribute) 바인딩에 setter가 필요해서 @Setter 사용
@Setter
@Getter
@NoArgsConstructor
public class ProductUpdateRequest {

	// 속성
	public static final Set<String> ALLOWED_CONTENT_TYPES = Set.of("image/jpeg", "image/png", "image/webp");

	@Pattern(regexp = "^.*\\S.*$", message = "상품명은 공백으로만 구성될 수 없습니다.")
	@Size(min = 1, max = 100, message = "상품명은 1글자이상 100글자이하여야 합니다.")
	private String name;
	@Min(value = 0, message = "가격은 0원 이상이어야 합니다.")
	private Long price;
	private Integer stock;
	private String description;

	// 상품 이미지 (비어 있으면 기존 이미지 유지)
	private MultipartFile imageFile;

	@AssertTrue(message = "JPEG, PNG, WebP 형식의 이미지만 업로드할 수 있습니다.")
	public boolean isFileTypeValid() {
		if (!hasFile()) {
			return true; //이미지 변경 없이 수정 가능
		}
		return ALLOWED_CONTENT_TYPES.contains(imageFile.getContentType());
	}

	// 업로드할 이미지가 있는지 (서비스에서 업로드 여부 판단)
	public boolean hasFile() {
		return imageFile != null && !imageFile.isEmpty();
	}
}
