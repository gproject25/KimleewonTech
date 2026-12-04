package com.kimleewontech.product.listener;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public class ProductImageReplacedEvent {
	private final String oldImageUrl; // 교체 전 이미지 URL
}
