
package com.cartnova.payment.controller;

import com.cartnova.payment.model.CreatePaymentRequest;
import com.cartnova.payment.model.Payment;
import com.cartnova.payment.model.PaymentStatus;
import com.cartnova.payment.service.PaymentService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Payment createPayment(
            @Valid @RequestBody CreatePaymentRequest request) {

        return paymentService.createPayment(request);
    }

    @GetMapping
    public List<Payment> getAllPayments() {
        return paymentService.getAllPayments();
    }

    @GetMapping("/{paymentId}")
    public Payment getPaymentById(
            @PathVariable String paymentId) {

        return paymentService.getPaymentById(paymentId);
    }

    @GetMapping("/order/{orderId}")
    public List<Payment> getPaymentsByOrderId(
            @PathVariable String orderId) {

        return paymentService.getPaymentsByOrderId(orderId);
    }

    @PatchMapping("/{paymentId}/status")
    public Payment updatePaymentStatus(
            @PathVariable String paymentId,
            @Valid @RequestBody StatusUpdateRequest request) {

        return paymentService.updatePaymentStatus(
                paymentId,
                request.getStatus()
        );
    }

    @PatchMapping("/{paymentId}/refund")
    public Payment refundPayment(
            @PathVariable String paymentId) {

        return paymentService.refundPayment(paymentId);
    }

    @PatchMapping("/{paymentId}/cancel")
    public Payment cancelPayment(
            @PathVariable String paymentId) {

        return paymentService.cancelPayment(paymentId);
    }

    public static class StatusUpdateRequest {

        @NotNull(message = "Payment status is required")
        private PaymentStatus status;

        public PaymentStatus getStatus() {
            return status;
        }

        public void setStatus(PaymentStatus status) {
            this.status = status;
        }
    }
}
