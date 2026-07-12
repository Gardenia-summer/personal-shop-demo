package com.personalshop;

import static org.assertj.core.api.Assertions.assertThat;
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
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class OrderFulfillmentIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void shouldRequireAdminAndPaidOrderToShip() throws Exception {
        String userAuthorization = bearer("user", "123456");
        String adminAuthorization = bearer("admin", "123456");
        CreatedOrder created = createOrder(userAuthorization, 1, 1);
        String shippingPayload = shippingPayload("顺丰速运", "SF10000001");

        mockMvc.perform(put("/api/admin/orders/{orderNo}/ship", created.orderNo())
                        .header("Authorization", userAuthorization)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(shippingPayload))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/admin/orders/{orderNo}/ship", created.orderNo())
                        .header("Authorization", adminAuthorization)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(shippingPayload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("只有已支付订单可以发货"));

        mockMvc.perform(put("/api/orders/{orderNo}/confirm", created.orderNo())
                        .header("Authorization", userAuthorization))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("只有已发货订单可以确认收货"));
    }

    @Test
    void shouldShipPaidOrderAndOnlyAllowOwnerToConfirmOnce() throws Exception {
        String userAuthorization = bearer("user", "123456");
        String adminAuthorization = bearer("admin", "123456");
        CreatedOrder created = createOrder(userAuthorization, 2, 1);
        paySuccess(userAuthorization, created.paymentNo(), "299.00");

        mockMvc.perform(put("/api/orders/{orderNo}/confirm", created.orderNo())
                        .header("Authorization", userAuthorization))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("只有已发货订单可以确认收货"));

        mockMvc.perform(put("/api/admin/orders/{orderNo}/ship", created.orderNo())
                        .header("Authorization", adminAuthorization)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(shippingPayload("  顺丰速运  ", "  SF10000002  ")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("SHIPPED"))
                .andExpect(jsonPath("$.data.shippingCompany").value("顺丰速运"))
                .andExpect(jsonPath("$.data.trackingNo").value("SF10000002"))
                .andExpect(jsonPath("$.data.shippedAt").isNotEmpty());

        Map<String, Object> shippedOrder = jdbcTemplate.queryForMap(
                "SELECT status, shipping_company, tracking_no, shipped_at "
                        + "FROM shop_order WHERE order_no = ?",
                created.orderNo()
        );
        assertThat(shippedOrder.get("status")).isEqualTo("SHIPPED");
        assertThat(shippedOrder.get("shipping_company")).isEqualTo("顺丰速运");
        assertThat(shippedOrder.get("tracking_no")).isEqualTo("SF10000002");
        assertThat(shippedOrder.get("shipped_at")).isNotNull();

        mockMvc.perform(put("/api/admin/orders/{orderNo}/ship", created.orderNo())
                        .header("Authorization", adminAuthorization)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(shippingPayload("圆通速递", "YT10000002")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("订单已发货，请勿重复发货"));

        mockMvc.perform(put("/api/orders/{orderNo}/confirm", created.orderNo())
                        .header("Authorization", adminAuthorization))
                .andExpect(status().isNotFound());

        mockMvc.perform(put("/api/orders/{orderNo}/confirm", created.orderNo())
                        .header("Authorization", userAuthorization))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("COMPLETED"))
                .andExpect(jsonPath("$.data.completedAt").isNotEmpty())
                .andExpect(jsonPath("$.data.shippingCompany").value("顺丰速运"))
                .andExpect(jsonPath("$.data.trackingNo").value("SF10000002"));

        mockMvc.perform(put("/api/orders/{orderNo}/confirm", created.orderNo())
                        .header("Authorization", userAuthorization))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("订单已完成，请勿重复确认收货"));

        Map<String, Object> completedOrder = jdbcTemplate.queryForMap(
                "SELECT status, completed_at FROM shop_order WHERE order_no = ?",
                created.orderNo()
        );
        assertThat(completedOrder.get("status")).isEqualTo("COMPLETED");
        assertThat(completedOrder.get("completed_at")).isNotNull();
    }

    private CreatedOrder createOrder(
            String authorization,
            long productId,
            int quantity
    ) throws Exception {
        long addressId = createAddress(authorization);
        MvcResult result = mockMvc.perform(post("/api/orders")
                        .header("Authorization", authorization)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "addressId", addressId,
                                "items", List.of(Map.of(
                                        "productId", productId,
                                        "quantity", quantity
                                ))
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode data = responseData(result);
        return new CreatedOrder(
                data.path("orderNo").asText(),
                data.path("paymentNo").asText()
        );
    }

    private long createAddress(String authorization) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/addresses")
                        .header("Authorization", authorization)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "receiverName", "履约测试用户",
                                "receiverPhone", "13800000055",
                                "province", "广东省",
                                "city", "广州市",
                                "district", "天河区",
                                "detailAddress", "履约测试路 12 号",
                                "isDefault", true
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        return responseData(result).path("id").asLong();
    }

    private void paySuccess(
            String authorization,
            String paymentNo,
            String amount
    ) throws Exception {
        mockMvc.perform(post("/api/payments/mock/success")
                        .header("Authorization", authorization)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "paymentNo", paymentNo,
                                "amount", new BigDecimal(amount)
                        ))))
                .andExpect(status().isOk());
    }

    private String shippingPayload(String shippingCompany, String trackingNo) throws Exception {
        return objectMapper.writeValueAsString(Map.of(
                "shippingCompany", shippingCompany,
                "trackingNo", trackingNo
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

    private JsonNode responseData(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString()).path("data");
    }

    private record CreatedOrder(String orderNo, String paymentNo) {
    }
}
