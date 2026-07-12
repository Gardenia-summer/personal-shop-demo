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
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class OrderIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void shouldCalculatePriceOnServerAndPersistSnapshotsAndPayment() throws Exception {
        String authorization = bearer("user", "123456");
        long addressId = createAddress(authorization, "价格校验地址");

        addCartItem(authorization, 1, 2);
        addCartItem(authorization, 2, 1);

        Map<String, Object> payload = Map.of(
                "addressId", addressId,
                "payAmount", 0.01,
                "items", List.of(
                        Map.of("productId", 1, "quantity", 2, "price", 0.01),
                        Map.of("productId", 2, "quantity", 1, "price", 0.01)
                )
        );
        MvcResult result = mockMvc.perform(post("/api/orders")
                        .header("Authorization", authorization)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.orderNo").isNotEmpty())
                .andExpect(jsonPath("$.data.paymentNo").isNotEmpty())
                .andExpect(jsonPath("$.data.payAmount").value(8297.00))
                .andReturn();

        JsonNode created = responseData(result);
        String orderNo = created.path("orderNo").asText();
        String paymentNo = created.path("paymentNo").asText();
        assertThat(orderNo).startsWith("ORD");
        assertThat(paymentNo).startsWith("PAY");

        Map<String, Object> order = jdbcTemplate.queryForMap(
                "SELECT * FROM shop_order WHERE order_no = ?",
                orderNo
        );
        assertThat(order.get("status")).isEqualTo("PENDING_PAYMENT");
        assertThat((BigDecimal) order.get("total_amount")).isEqualByComparingTo("8297.00");
        assertThat((BigDecimal) order.get("pay_amount")).isEqualByComparingTo("8297.00");
        assertThat(order.get("receiver_address").toString()).contains("价格校验地址");

        List<Map<String, Object>> items = jdbcTemplate.queryForList(
                "SELECT * FROM order_item WHERE order_no = ? ORDER BY product_id",
                orderNo
        );
        assertThat(items).hasSize(2);
        assertThat(items.get(0).get("product_name_snapshot")).isEqualTo("智能手机 Pro");
        assertThat((BigDecimal) items.get(0).get("unit_price_snapshot"))
                .isEqualByComparingTo("3999.00");
        assertThat((BigDecimal) items.get(0).get("subtotal"))
                .isEqualByComparingTo("7998.00");

        Map<String, Object> payment = jdbcTemplate.queryForMap(
                "SELECT * FROM payment WHERE payment_no = ?",
                paymentNo
        );
        assertThat(payment.get("provider")).isEqualTo("MOCK");
        assertThat(payment.get("status")).isEqualTo("INIT");
        assertThat((BigDecimal) payment.get("amount")).isEqualByComparingTo("8297.00");

        Integer stock = jdbcTemplate.queryForObject(
                "SELECT stock FROM product WHERE id = 1",
                Integer.class
        );
        Integer inventoryLogs = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM inventory_log WHERE order_no = ?",
                Integer.class,
                orderNo
        );
        Integer activeCartItems = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM cart_item WHERE user_id = 2 AND deleted = 0",
                Integer.class
        );
        assertThat(stock).isEqualTo(100);
        assertThat(inventoryLogs).isZero();
        assertThat(activeCartItems).isZero();

        mockMvc.perform(get("/api/orders/{orderNo}", orderNo)
                        .header("Authorization", authorization))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items.length()").value(2))
                .andExpect(jsonPath("$.data.paymentProvider").value("MOCK"))
                .andExpect(jsonPath("$.data.paymentStatus").value("INIT"));
    }

    @Test
    void shouldRejectInvalidProductsWithoutCreatingPartialOrder() throws Exception {
        String authorization = bearer("user", "123456");
        long addressId = createAddress(authorization, "失败事务地址");

        mockMvc.perform(post("/api/orders")
                        .header("Authorization", authorization)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(orderPayload(addressId, 3, 1)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("商品已下架：草稿耳机"));

        mockMvc.perform(post("/api/orders")
                        .header("Authorization", authorization)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(orderPayload(addressId, 1, 101)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("商品库存不足：智能手机 Pro"));

        Integer orders = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM shop_order", Integer.class);
        Integer items = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM order_item", Integer.class);
        Integer payments = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM payment", Integer.class);
        assertThat(orders).isZero();
        assertThat(items).isZero();
        assertThat(payments).isZero();
    }

    @Test
    void shouldIsolateUserOrdersAndAllowAdminToQueryAllOrders() throws Exception {
        mockMvc.perform(get("/api/orders"))
                .andExpect(status().isUnauthorized());

        String userAuthorization = bearer("user", "123456");
        String adminAuthorization = bearer("admin", "123456");
        long addressId = createAddress(userAuthorization, "权限校验地址");
        String orderNo = createOrder(userAuthorization, addressId, 1, 1)
                .path("orderNo")
                .asText();

        mockMvc.perform(get("/api/orders/{orderNo}", orderNo)
                        .header("Authorization", adminAuthorization))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/orders")
                        .header("Authorization", adminAuthorization))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(0));

        mockMvc.perform(get("/api/admin/orders")
                        .header("Authorization", userAuthorization))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/admin/orders")
                        .header("Authorization", adminAuthorization)
                        .param("status", "PENDING_PAYMENT")
                        .param("orderNo", orderNo.substring(0, 12)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.records[0].orderNo").value(orderNo))
                .andExpect(jsonPath("$.data.records[0].username").value("user"));

        mockMvc.perform(get("/api/admin/orders/{orderNo}", orderNo)
                        .header("Authorization", adminAuthorization))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.userId").value(2))
                .andExpect(jsonPath("$.data.username").value("user"));
    }

    @Test
    void shouldOnlyCancelPendingPaymentOrderAndClosePayment() throws Exception {
        String authorization = bearer("user", "123456");
        long addressId = createAddress(authorization, "取消订单地址");
        JsonNode created = createOrder(authorization, addressId, 2, 1);
        String orderNo = created.path("orderNo").asText();
        String paymentNo = created.path("paymentNo").asText();

        mockMvc.perform(put("/api/orders/{orderNo}/cancel", orderNo)
                        .header("Authorization", authorization))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CANCELLED"))
                .andExpect(jsonPath("$.data.cancelledAt").isNotEmpty())
                .andExpect(jsonPath("$.data.paymentStatus").value("CLOSED"));

        String orderStatus = jdbcTemplate.queryForObject(
                "SELECT status FROM shop_order WHERE order_no = ?",
                String.class,
                orderNo
        );
        String paymentStatus = jdbcTemplate.queryForObject(
                "SELECT status FROM payment WHERE payment_no = ?",
                String.class,
                paymentNo
        );
        assertThat(orderStatus).isEqualTo("CANCELLED");
        assertThat(paymentStatus).isEqualTo("CLOSED");

        mockMvc.perform(put("/api/orders/{orderNo}/cancel", orderNo)
                        .header("Authorization", authorization))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("只有待支付订单可以取消"));
    }

    private long createAddress(String authorization, String detailAddress) throws Exception {
        Map<String, Object> payload = Map.of(
                "receiverName", "测试用户",
                "receiverPhone", "13800000088",
                "province", "广东省",
                "city", "广州市",
                "district", "天河区",
                "detailAddress", detailAddress,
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

    private void addCartItem(String authorization, long productId, int quantity) throws Exception {
        mockMvc.perform(post("/api/cart/items")
                        .header("Authorization", authorization)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "productId", productId,
                                "quantity", quantity
                        ))))
                .andExpect(status().isOk());
    }

    private JsonNode createOrder(
            String authorization,
            long addressId,
            long productId,
            int quantity
    ) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/orders")
                        .header("Authorization", authorization)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(orderPayload(addressId, productId, quantity)))
                .andExpect(status().isOk())
                .andReturn();
        return responseData(result);
    }

    private String orderPayload(long addressId, long productId, int quantity) throws Exception {
        return objectMapper.writeValueAsString(Map.of(
                "addressId", addressId,
                "items", List.of(Map.of(
                        "productId", productId,
                        "quantity", quantity
                ))
        ));
    }

    private String bearer(String username, String password) throws Exception {
        String payload = objectMapper.writeValueAsString(Map.of(
                "username", username,
                "password", password
        ));
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andReturn();
        return "Bearer " + responseData(result).path("token").asText();
    }

    private JsonNode responseData(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString()).path("data");
    }
}
