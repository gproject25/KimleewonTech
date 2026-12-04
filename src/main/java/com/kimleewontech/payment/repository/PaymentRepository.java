package com.kimleewontech.payment.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.kimleewontech.payment.entity.Payment;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

	Optional<Payment> findByPortonePaymentId(String portonePaymentId); // 결제 확인 · 웹훅

	Optional<Payment> findByOrderId(Long orderId); // 환불 (주문 번호로 결제 찾기)
}