package com.kimleewontech.product.listener;

import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.kimleewontech.common.storage.ImageStorage;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class ProductImageEventListener {
	private final ImageStorage imageStorage;

	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	public void deleteOldImage(ProductImageReplacedEvent event) {
		imageStorage.delete(event.getOldImageUrl());
	}
}
