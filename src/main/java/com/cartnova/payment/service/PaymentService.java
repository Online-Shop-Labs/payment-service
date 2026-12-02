
package com.cartnova.payment.service;

import com.cartnova.payment.model.CreatePaymentRequest;
import com.cartnova.payment.model.Payment;
import com.cartnova.payment.model.PaymentStatus;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class PaymentService {

    private final ConcurrentHashMap<String, Payment> payments =
            new ConcurrentHashMap<>();

    public Payment createPayment(CreatePaymentRequest request) {

        String paymentId = UUID.randomUUID().toString();
        LocalDateTime now = LocalDateTime.now();

        Payment payment = new Payment(
                paymentId,
                request.getOrderId(),
                request.getCustomerId(),
                request.getAmount(),
                request.getCurrency(),
                request.getPaymentMethod(),
                PaymentStatus.INITIATED,
                null,
                null,
                now,
                now
        );

        payments.put(paymentId, payment);

        return payment;
    }

    public List<Payment> getAllPayments() {

        return payments.values()
                .stream()
                .sorted(Comparator.comparing(
                        Payment::getCreatedAt
                ).reversed())
                .toList();
    }

    public Payment getPaymentById(String paymentId) {

        Payment payment = payments.get(paymentId);

        if (payment == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Payment not found: " + paymentId
            );
        }

        return payment;
    }

    public List<Payment> getPaymentsByOrderId(String orderId) {

        return payments.values()
                .stream()
                .filter(payment ->
                        payment.getOrderId().equals(orderId))
                .sorted(Comparator.comparing(
                        Payment::getCreatedAt
                ).reversed())
                .toList();
    }

    public Payment updatePaymentStatus(
            String paymentId,
            PaymentStatus newStatus) {

        Payment payment = getPaymentById(paymentId);

        if (payment.getStatus() == PaymentStatus.SUCCESS
                || payment.getStatus() == PaymentStatus.FAILED
                || payment.getStatus() == PaymentStatus.REFUNDED
                || payment.getStatus() == PaymentStatus.CANCELLED) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Payment is already in a terminal state"
            );
        }

        payment.setStatus(newStatus);
        payment.setUpdatedAt(LocalDateTime.now());

        if (newStatus == PaymentStatus.SUCCESS) {
            payment.setTransactionReference(
                    "TXN-" + UUID.randomUUID()
            );
            payment.setFailureReason(null);
        }

        if (newStatus == PaymentStatus.FAILED) {
            payment.setFailureReason(
                    "Payment processing failed"
            );
        }

        return payment;
    }

    public Payment refundPayment(String paymentId) {

        Payment payment = getPaymentById(paymentId);

        if (payment.getStatus() != PaymentStatus.SUCCESS) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only successful payments can be refunded"
            );
        }

        payment.setStatus(PaymentStatus.REFUNDED);
        payment.setUpdatedAt(LocalDateTime.now());

        return payment;
    }

    public Payment cancelPayment(String paymentId) {

        Payment payment = getPaymentById(paymentId);

        if (payment.getStatus() != PaymentStatus.INITIATED
                && payment.getStatus() != PaymentStatus.PROCESSING) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only initiated or processing payments can be cancelled"
            );
        }

        payment.setStatus(PaymentStatus.CANCELLED);
        payment.setUpdatedAt(LocalDateTime.now());

        return payment;
    }
}
