package com.kimleewontech.product.dto.request;

import java.util.Set;

import org.springframework.web.multipart.MultipartFile;

import com.kimleewontech.product.enums.ProductStatus;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// multipart(@ModelAttribute) 바인딩에 setter가 필요해서 @Setter 사용
@Setter
@Getter
@NoArgsConstructor
public class ProductCreateRequest {

	// 속성
	public static final Set<String> ALLOWED_CONTENT_TYPES = Set.of("image/jpeg", "image/png", "image/webp");

	@NotBlank(message = "상품명은 NULL이거나 비어있으면 안됩니다.")
	@Size(min = 1, max = 100, message = "상품명은 1글자이상 100글자이하여야 합니다.")
	private String name;
	@NotNull(message = "가격은 필수입니다.")
	@Min(value = 0, message = "가격은 0원 이상이어야 합니다.")
	private Long price;
	@NotNull(message = "재고 수량은 필수입니다.")
	@Min(value = 0, message = "재고는 0개 이상이어야 합니다.")
	private Integer stock;
	private ProductStatus status;
	private String description;

	// 상품 이미지 (선택, 비어 있으면 이미지 없이 등록)
	private MultipartFile imageFile;

	@AssertTrue(message = "JPEG, PNG, WebP 형식의 이미지만 업로드할 수 있습니다.")
	public boolean isFileTypeValid() {
		if (!hasFile()) {
			return true; // 이미지 없이 등록 가능
		}
		return ALLOWED_CONTENT_TYPES.contains(imageFile.getContentType());
	}

	// 업로드할 이미지가 있는지 (서비스에서 업로드 여부 판단)
	public boolean hasFile() {
		return imageFile != null && !imageFile.isEmpty();
	}
}
