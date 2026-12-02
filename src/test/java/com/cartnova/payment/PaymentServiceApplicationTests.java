
package com.cartnova.payment;

import com.cartnova.payment.model.Payment;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class PaymentServiceApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private static final String PAYMENT_REQUEST = """
            {
                "orderId": "ORDER-001",
                "customerId": "CUSTOMER-001",
                "amount": 2998.00,
                "currency": "INR",
                "paymentMethod": "UPI"
            }
            """;

    @Test
    void contextLoads() {
    }

    @Test
    void shouldCreatePayment() throws Exception {

        mockMvc.perform(post("/api/payments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(PAYMENT_REQUEST))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.paymentId").exists())
                .andExpect(jsonPath("$.orderId").value("ORDER-001"))
                .andExpect(jsonPath("$.customerId").value("CUSTOMER-001"))
                .andExpect(jsonPath("$.amount").value(2998.00))
                .andExpect(jsonPath("$.currency").value("INR"))
                .andExpect(jsonPath("$.paymentMethod").value("UPI"))
                .andExpect(jsonPath("$.status").value("INITIATED"));
    }

    @Test
    void shouldRejectPaymentWithoutOrderId() throws Exception {

        String request = """
                {
                    "customerId": "CUSTOMER-001",
                    "amount": 2998.00,
                    "currency": "INR",
                    "paymentMethod": "UPI"
                }
                """;

        mockMvc.perform(post("/api/payments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldRejectPaymentWithInvalidAmount() throws Exception {

        String request = """
                {
                    "orderId": "ORDER-001",
                    "customerId": "CUSTOMER-001",
                    "amount": 0,
                    "currency": "INR",
                    "paymentMethod": "UPI"
                }
                """;

        mockMvc.perform(post("/api/payments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldRejectPaymentWithInvalidCurrency() throws Exception {

        String request = """
                {
                    "orderId": "ORDER-001",
                    "customerId": "CUSTOMER-001",
                    "amount": 100.00,
                    "currency": "rupees",
                    "paymentMethod": "UPI"
                }
                """;

        mockMvc.perform(post("/api/payments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldGetAllPayments() throws Exception {

        mockMvc.perform(get("/api/payments"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    void shouldGetPaymentById() throws Exception {

        Payment payment = createTestPayment();

        mockMvc.perform(get("/api/payments/" + payment.getPaymentId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paymentId")
                        .value(payment.getPaymentId()))
                .andExpect(jsonPath("$.status").value("INITIATED"));
    }

    @Test
    void shouldGetPaymentsByOrderId() throws Exception {

        Payment payment = createTestPayment();

        mockMvc.perform(get(
                        "/api/payments/order/" + payment.getOrderId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].orderId")
                        .value(payment.getOrderId()));
    }

    @Test
    void shouldUpdatePaymentStatusToSuccess() throws Exception {

        Payment payment = createTestPayment();

        mockMvc.perform(patch(
                        "/api/payments/" + payment.getPaymentId() + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status":"SUCCESS"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUCCESS"))
                .andExpect(jsonPath("$.transactionReference").exists());
    }

    @Test
    void shouldRefundSuccessfulPayment() throws Exception {

        Payment payment = createTestPayment();

        mockMvc.perform(patch(
                        "/api/payments/" + payment.getPaymentId() + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status":"SUCCESS"}
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(patch(
                        "/api/payments/" + payment.getPaymentId() + "/refund"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REFUNDED"));
    }

    @Test
    void shouldRejectRefundForInitiatedPayment() throws Exception {

        Payment payment = createTestPayment();

        mockMvc.perform(patch(
                        "/api/payments/" + payment.getPaymentId() + "/refund"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldCancelInitiatedPayment() throws Exception {

        Payment payment = createTestPayment();

        mockMvc.perform(patch(
                        "/api/payments/" + payment.getPaymentId() + "/cancel"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
    }

    @Test
    void shouldReturnNotFoundForUnknownPayment() throws Exception {

        mockMvc.perform(get(
                        "/api/payments/unknown-payment-id"))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldReturnActuatorHealth() throws Exception {

        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    private Payment createTestPayment() throws Exception {

        String uniqueOrderId = "ORDER-" + UUID.randomUUID();

        String request = PAYMENT_REQUEST.replace(
                "ORDER-001",
                uniqueOrderId
        );

        String response = mockMvc.perform(post("/api/payments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return objectMapper.readValue(response, Payment.class);
    }
}
