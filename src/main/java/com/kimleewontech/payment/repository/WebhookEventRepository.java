package com.kimleewontech.payment.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.kimleewontech.payment.entity.WebhookEvent;

public interface WebhookEventRepository extends JpaRepository<WebhookEvent, Long> {

	boolean existsByWebhookId(String webhookId);
}
