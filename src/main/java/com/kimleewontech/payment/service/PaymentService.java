package com.kimleewontech.payment.service;

import java.time.LocalDateTime;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kimleewontech.common.exception.BusinessException;
import com.kimleewontech.common.exception.ErrorCode;
import com.kimleewontech.order.entity.Order;
import com.kimleewontech.payment.dto.info.PaymentOrderDetailedInfo;
import com.kimleewontech.payment.dto.info.RefundOrderDetailedInfo;
import com.kimleewontech.payment.entity.Payment;
import com.kimleewontech.payment.entity.Refund;
import com.kimleewontech.payment.repository.PaymentRepository;
import com.kimleewontech.payment.repository.RefundRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PaymentService {

	private final PaymentRepository paymentRepository;
	private final RefundRepository refundRepository;

	// 주문 생성 때 OrderService가 호출 → 응답에 넣을 portonePaymentId 반환
	@Transactional
	public String createPayment(Order order) {
		Payment payment = paymentRepository.save(Payment.create(order));
		return payment.getPortonePaymentId();
	}

	// 결제 확인 · 웹훅
	public Payment findPayment(String portonePaymentId) {
		return paymentRepository.findByPortonePaymentId(portonePaymentId)
			.orElseThrow(() -> new BusinessException(ErrorCode.PAYMENT_NOT_FOUND));
	}

	// 환불
	public Payment findPaymentByOrderId(Long orderId) {
		return paymentRepository.findByOrderId(orderId)
			.orElseThrow(() -> new BusinessException(ErrorCode.PAYMENT_NOT_FOUND));
	}

	// 결제 확인 성공 (READY → PAID)
	@Transactional
	public void completePayment(String portonePaymentId, String method, LocalDateTime approvedAt) {
		findPayment(portonePaymentId).markPaid(method, approvedAt);
	}

	// 결제 안 됨 · 금액 불일치 (READY → FAILED)
	@Transactional
	public void failPayment(String portonePaymentId) {
		findPayment(portonePaymentId).markFailed();
	}

	// 결제 전 주문 취소 · 30분 만료 (READY -> CANCELLED)
	@Transactional
	public void cancelPayment(Long orderId) {
		// 결제 정보 조회 + 상태 업데이트
		paymentRepository.findByOrderId(orderId)
			.filter(Payment::isReady)
			.ifPresent(Payment::cancel);
	}

	// 환불 (PAID → REFUNDED)
	@Transactional
	public void refundPayment(Long orderId) {
		findPaymentByOrderId(orderId).refund();
	}

	// 환불 이력 저장 (환불 시퀀스 -> 8번 refunds 저장)
	@Transactional
	public Refund createRefund(Order order, String reason) {
		Payment payment = findPaymentByOrderId(order.getId());
		return refundRepository.save(Refund.create(order, payment.getAmount(), reason));
	}

	// 관리자 주문 상세에서 사용
	public PaymentOrderDetailedInfo findOrderDetailedInfo(Long orderId) {
		return paymentRepository.findByOrderId(orderId)
			.map(PaymentOrderDetailedInfo::from)
			.orElse(null);
	}

	// 관리자 주문 상세에서 사용
	public RefundOrderDetailedInfo findRefundDetailedInfo(Long orderId) {
		return refundRepository.findByOrder_Id(orderId)
			.map(RefundOrderDetailedInfo::from)
			.orElse(null);
	}
}