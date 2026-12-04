package com.kimleewontech.payment.service;

import java.time.LocalDateTime;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kimleewontech.common.exception.BusinessException;
import com.kimleewontech.common.exception.ErrorCode;
import com.kimleewontech.order.entity.Order;
import com.kimleewontech.payment.entity.Payment;
import com.kimleewontech.payment.repository.PaymentRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PaymentService {

	private final PaymentRepository paymentRepository;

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

	// 결제 전 주문 취소 · 30분 만료 (READY → CANCELLED)
	@Transactional
	public void cancelPayment(Long orderId) {
		findPaymentByOrderId(orderId).cancel();
	}

	// 환불 (PAID → REFUNDED)
	@Transactional
	public void refundPayment(Long orderId) {
		findPaymentByOrderId(orderId).refund();
	}
}
