package com.personalshop;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Sql(scripts = {"/schema.sql", "/data.sql"}, executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD)
@Sql(scripts = {"/schema.sql", "/data.sql"}, executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD)
class PaymentIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void shouldProcessSuccessOnceAndReturnIdempotentlyForDuplicateSuccess() throws Exception {
        String authorization = bearer("user", "123456");
        CreatedPayment created = createPayment(authorization, 1, 2);

        mockMvc.perform(post("/api/payments/mock/success")
                        .header("Authorization", authorization)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(paymentPayload(created.paymentNo(), "7998.00")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.payment.status").value("SUCCESS"))
                .andExpect(jsonPath("$.data.payment.orderStatus").value("PAID"))
                .andExpect(jsonPath("$.data.idempotent").value(false));

        mockMvc.perform(post("/api/payments/mock/success")
                        .header("Authorization", authorization)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(paymentPayload(created.paymentNo(), "7998.00")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.payment.status").value("SUCCESS"))
                .andExpect(jsonPath("$.data.idempotent").value(true));

        mockMvc.perform(get("/api/payments/{paymentNo}", created.paymentNo())
                        .header("Authorization", authorization))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("SUCCESS"))
                .andExpect(jsonPath("$.data.orderStatus").value("PAID"))
                .andExpect(jsonPath("$.data.paidAt").isNotEmpty());

        Integer stock = jdbcTemplate.queryForObject(
                "SELECT stock FROM product WHERE id = 1",
                Integer.class
        );
        Map<String, Object> inventoryLog = jdbcTemplate.queryForMap(
                "SELECT * FROM inventory_log WHERE order_no = ?",
                created.orderNo()
        );
        Integer inventoryLogCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM inventory_log WHERE order_no = ?",
                Integer.class,
                created.orderNo()
        );
        Integer notifyLogCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM payment_notify_log WHERE payment_no = ?",
                Integer.class,
                created.paymentNo()
        );
        assertThat(stock).isEqualTo(98);
        assertThat(inventoryLogCount).isEqualTo(1);
        assertThat(inventoryLog.get("change_type")).isEqualTo("PAYMENT_DEDUCT");
        assertThat(inventoryLog.get("change_quantity")).isEqualTo(-2);
        assertThat(inventoryLog.get("stock_before")).isEqualTo(100);
        assertThat(inventoryLog.get("stock_after")).isEqualTo(98);
        assertThat(notifyLogCount).isEqualTo(2);
    }

    @Test
    void shouldRejectAmountMismatchAndKeepFailureNotifyLog() throws Exception {
        String authorization = bearer("user", "123456");
        CreatedPayment created = createPayment(authorization, 1, 1);

        mockMvc.perform(post("/api/payments/mock/success")
                        .header("Authorization", authorization)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(paymentPayload(created.paymentNo(), "0.01")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("通知金额与支付单金额不一致"));

        assertPaymentAndOrderStatus(created, "INIT", "PENDING_PAYMENT");
        assertThat(currentStock(1)).isEqualTo(100);
        assertThat(count("inventory_log", "order_no", created.orderNo())).isZero();

        Map<String, Object> notifyLog = jdbcTemplate.queryForMap(
                "SELECT * FROM payment_notify_log WHERE payment_no = ?",
                created.paymentNo()
        );
        assertThat(notifyLog.get("process_status")).isEqualTo("FAILED");
        assertThat(notifyLog.get("process_message")).isEqualTo("通知金额与支付单金额不一致");
    }

    @Test
    void shouldRejectSuccessForCancelledOrderAndRecordReason() throws Exception {
        String authorization = bearer("user", "123456");
        CreatedPayment created = createPayment(authorization, 2, 1);

        mockMvc.perform(put("/api/orders/{orderNo}/cancel", created.orderNo())
                        .header("Authorization", authorization))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/payments/mock/success")
                        .header("Authorization", authorization)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(paymentPayload(created.paymentNo(), "299.00")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("已取消订单不能支付成功"));

        assertPaymentAndOrderStatus(created, "CLOSED", "CANCELLED");
        assertThat(currentStock(2)).isEqualTo(80);
        assertThat(count("inventory_log", "order_no", created.orderNo())).isZero();
        assertThat(failedNotifyMessage(created.paymentNo()))
                .isEqualTo("已取消订单不能支付成功");
    }

    @Test
    void shouldRollbackSuccessWhenStockIsInsufficientAndRecordReason() throws Exception {
        String authorization = bearer("user", "123456");
        CreatedPayment created = createPayment(authorization, 1, 2);
        jdbcTemplate.update("UPDATE product SET stock = 1 WHERE id = 1");

        mockMvc.perform(post("/api/payments/mock/success")
                        .header("Authorization", authorization)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(paymentPayload(created.paymentNo(), "7998.00")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("商品库存不足：智能手机 Pro"));

        assertPaymentAndOrderStatus(created, "INIT", "PENDING_PAYMENT");
        assertThat(currentStock(1)).isEqualTo(1);
        assertThat(count("inventory_log", "order_no", created.orderNo())).isZero();
        assertThat(failedNotifyMessage(created.paymentNo()))
                .isEqualTo("商品库存不足：智能手机 Pro");
    }

    @Test
    void shouldHandleFailTimeoutAndProtectPaymentOwnership() throws Exception {
        String userAuthorization = bearer("user", "123456");
        String adminAuthorization = bearer("admin", "123456");
        CreatedPayment failedPayment = createPayment(userAuthorization, 1, 1);

        mockMvc.perform(post("/api/payments/mock/fail")
                        .header("Authorization", userAuthorization)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(paymentPayload(failedPayment.paymentNo(), "3999.00")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.payment.status").value("FAILED"))
                .andExpect(jsonPath("$.data.payment.orderStatus").value("PENDING_PAYMENT"))
                .andExpect(jsonPath("$.data.idempotent").value(false));

        mockMvc.perform(post("/api/payments/mock/fail")
                        .header("Authorization", userAuthorization)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(paymentPayload(failedPayment.paymentNo(), "3999.00")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.idempotent").value(true));

        CreatedPayment timeoutPayment = createPayment(userAuthorization, 2, 1);
        mockMvc.perform(post("/api/payments/mock/timeout")
                        .header("Authorization", userAuthorization)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(paymentPayload(timeoutPayment.paymentNo(), "299.00")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.payment.status").value("TIMEOUT"))
                .andExpect(jsonPath("$.data.payment.orderStatus").value("PENDING_PAYMENT"));

        mockMvc.perform(get("/api/payments/{paymentNo}", failedPayment.paymentNo()))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/payments/{paymentNo}", failedPayment.paymentNo())
                        .header("Authorization", adminAuthorization))
                .andExpect(status().isNotFound());

        assertThat(count("inventory_log", "order_no", failedPayment.orderNo())).isZero();
        assertThat(count("inventory_log", "order_no", timeoutPayment.orderNo())).isZero();
        assertThat(count("payment_notify_log", "payment_no", failedPayment.paymentNo()))
                .isEqualTo(2);
        assertThat(count("payment_notify_log", "payment_no", timeoutPayment.paymentNo()))
                .isEqualTo(1);
    }

    private CreatedPayment createPayment(
            String authorization,
            long productId,
            int quantity
    ) throws Exception {
        long addressId = createAddress(authorization);
        Map<String, Object> orderPayload = Map.of(
                "addressId", addressId,
                "items", List.of(Map.of(
                        "productId", productId,
                        "quantity", quantity
                ))
        );
        MvcResult result = mockMvc.perform(post("/api/orders")
                        .header("Authorization", authorization)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(orderPayload)))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode data = responseData(result);
        return new CreatedPayment(
                data.path("orderNo").asText(),
                data.path("paymentNo").asText()
        );
    }

    private long createAddress(String authorization) throws Exception {
        Map<String, Object> payload = Map.of(
                "receiverName", "支付测试用户",
                "receiverPhone", "13800000066",
                "province", "广东省",
                "city", "广州市",
                "district", "天河区",
                "detailAddress", "支付测试路 12 号",
                "isDefault", true
        );
        MvcResult result = mockMvc.perform(post("/api/addresses")
                        .header("Authorization", authorization)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isOk())
                .andReturn();
        return responseData(result).path("id").asLong();
    }

    private String paymentPayload(String paymentNo, String amount) throws Exception {
        return objectMapper.writeValueAsString(Map.of(
                "paymentNo", paymentNo,
                "amount", new BigDecimal(amount)
        ));
    }

    private String bearer(String username, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "username", username,
                                "password", password
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        return "Bearer " + responseData(result).path("token").asText();
    }

    private void assertPaymentAndOrderStatus(
            CreatedPayment created,
            String paymentStatus,
            String orderStatus
    ) {
        String actualPaymentStatus = jdbcTemplate.queryForObject(
                "SELECT status FROM payment WHERE payment_no = ?",
                String.class,
                created.paymentNo()
        );
        String actualOrderStatus = jdbcTemplate.queryForObject(
                "SELECT status FROM shop_order WHERE order_no = ?",
                String.class,
                created.orderNo()
        );
        assertThat(actualPaymentStatus).isEqualTo(paymentStatus);
        assertThat(actualOrderStatus).isEqualTo(orderStatus);
    }

    private int currentStock(long productId) {
        return jdbcTemplate.queryForObject(
                "SELECT stock FROM product WHERE id = ?",
                Integer.class,
                productId
        );
    }

    private int count(String table, String column, String value) {
        String sql = "SELECT COUNT(*) FROM " + table + " WHERE " + column + " = ?";
        return jdbcTemplate.queryForObject(sql, Integer.class, value);
    }

    private String failedNotifyMessage(String paymentNo) {
        return jdbcTemplate.queryForObject(
                "SELECT process_message FROM payment_notify_log "
                        + "WHERE payment_no = ? AND process_status = 'FAILED'",
                String.class,
                paymentNo
        );
    }

    private JsonNode responseData(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString()).path("data");
    }

    private record CreatedPayment(String orderNo, String paymentNo) {
    }
}
