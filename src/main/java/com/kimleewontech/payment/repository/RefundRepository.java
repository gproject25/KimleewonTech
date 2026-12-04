package com.kimleewontech.payment.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.kimleewontech.payment.entity.Refund;

public interface RefundRepository extends JpaRepository<Refund, Long> {
}
