package com.personalshop;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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
class CartAddressIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void shouldAccumulateCartItemsAndEnforceUserOwnership() throws Exception {
        mockMvc.perform(get("/api/cart"))
                .andExpect(status().isUnauthorized());

        String userAuthorization = "Bearer " + loginToken("user", "123456");
        String adminAuthorization = "Bearer " + loginToken("admin", "123456");

        MvcResult firstAdd = mockMvc.perform(post("/api/cart/items")
                        .header("Authorization", userAuthorization)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":1,\"quantity\":2}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items.length()").value(1))
                .andExpect(jsonPath("$.data.items[0].quantity").value(2))
                .andReturn();
        long cartItemId = responseData(firstAdd).path("items").get(0).path("id").asLong();

        mockMvc.perform(post("/api/cart/items")
                        .header("Authorization", userAuthorization)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":1,\"quantity\":3}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items.length()").value(1))
                .andExpect(jsonPath("$.data.items[0].quantity").value(5))
                .andExpect(jsonPath("$.data.selectedQuantity").value(5))
                .andExpect(jsonPath("$.data.selectedAmount").value(19995.00));

        mockMvc.perform(get("/api/cart")
                        .header("Authorization", adminAuthorization))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items.length()").value(0));

        mockMvc.perform(put("/api/cart/items/{id}", cartItemId)
                        .header("Authorization", adminAuthorization)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\":1}"))
                .andExpect(status().isNotFound());

        mockMvc.perform(delete("/api/cart/items/{id}", cartItemId)
                        .header("Authorization", adminAuthorization))
                .andExpect(status().isNotFound());

        mockMvc.perform(put("/api/cart/items/{id}", cartItemId)
                        .header("Authorization", userAuthorization)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\":0}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/cart/items")
                        .header("Authorization", userAuthorization)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":3,\"quantity\":1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("商品不存在或未上架"));

        mockMvc.perform(put("/api/cart/items/{id}", cartItemId)
                        .header("Authorization", userAuthorization)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\":4,\"selected\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].quantity").value(4))
                .andExpect(jsonPath("$.data.items[0].selected").value(false))
                .andExpect(jsonPath("$.data.selectedAmount").value(0));

        mockMvc.perform(delete("/api/cart")
                        .header("Authorization", userAuthorization))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items.length()").value(0));
    }

    @Test
    void shouldKeepAddressesIsolatedAndOnlyOneDefault() throws Exception {
        String userAuthorization = "Bearer " + loginToken("user", "123456");
        String adminAuthorization = "Bearer " + loginToken("admin", "123456");

        MvcResult firstCreate = createAddress(
                userAuthorization,
                "张三",
                "13800000010",
                "第一条地址",
                false
        );
        long firstAddressId = responseData(firstCreate).path("id").asLong();
        assertThat(responseData(firstCreate).path("isDefault").asBoolean()).isTrue();

        MvcResult secondCreate = createAddress(
                userAuthorization,
                "李四",
                "13800000011",
                "第二条地址",
                true
        );
        long secondAddressId = responseData(secondCreate).path("id").asLong();

        mockMvc.perform(get("/api/addresses")
                        .header("Authorization", userAuthorization))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[0].id").value(secondAddressId))
                .andExpect(jsonPath("$.data[0].isDefault").value(true))
                .andExpect(jsonPath("$.data[1].isDefault").value(false));

        mockMvc.perform(get("/api/addresses")
                        .header("Authorization", adminAuthorization))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(0));

        mockMvc.perform(put("/api/addresses/{id}/default", firstAddressId)
                        .header("Authorization", adminAuthorization))
                .andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/addresses/{id}", firstAddressId)
                        .header("Authorization", adminAuthorization))
                .andExpect(status().isNotFound());

        mockMvc.perform(put("/api/addresses/{id}", secondAddressId)
                        .header("Authorization", userAuthorization)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(addressJson("李四修改", "13800000011", "修改后的地址", true)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.receiverName").value("李四修改"));

        mockMvc.perform(delete("/api/addresses/{id}", secondAddressId)
                        .header("Authorization", userAuthorization))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/addresses")
                        .header("Authorization", userAuthorization))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].id").value(firstAddressId))
                .andExpect(jsonPath("$.data[0].isDefault").value(true));

        Integer deleted = jdbcTemplate.queryForObject(
                "SELECT deleted FROM user_address WHERE id = ?",
                Integer.class,
                secondAddressId
        );
        assertThat(deleted).isEqualTo(1);
    }

    private MvcResult createAddress(
            String authorization,
            String receiverName,
            String receiverPhone,
            String detailAddress,
            boolean isDefault
    ) throws Exception {
        return mockMvc.perform(post("/api/addresses")
                        .header("Authorization", authorization)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(addressJson(receiverName, receiverPhone, detailAddress, isDefault)))
                .andExpect(status().isOk())
                .andReturn();
    }

    private String addressJson(
            String receiverName,
            String receiverPhone,
            String detailAddress,
            boolean isDefault
    ) throws Exception {
        return objectMapper.writeValueAsString(new AddressPayload(
                receiverName,
                receiverPhone,
                "广东省",
                "广州市",
                "天河区",
                detailAddress,
                isDefault
        ));
    }

    private String loginToken(String username, String password) throws Exception {
        String payload = objectMapper.writeValueAsString(new LoginPayload(username, password));
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andReturn();
        return responseData(result).path("token").asText();
    }

    private JsonNode responseData(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString()).path("data");
    }

    private record LoginPayload(String username, String password) {
    }

    private record AddressPayload(
            String receiverName,
            String receiverPhone,
            String province,
            String city,
            String district,
            String detailAddress,
            Boolean isDefault
    ) {
    }
}
