package com.kimleewontech.payment.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.kimleewontech.payment.entity.Refund;

public interface RefundRepository extends JpaRepository<Refund, Long> {
	Optional<Refund> findByOrder_Id(Long orderId);
}
