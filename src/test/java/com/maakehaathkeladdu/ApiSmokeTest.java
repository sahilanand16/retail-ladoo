package com.maakehaathkeladdu;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {"spring.datasource.url=jdbc:h2:mem:test;DB_CLOSE_DELAY=-1", "app.admin.default-pin=1234"})
@AutoConfigureMockMvc
class ApiSmokeTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    @Test
    void orderCanBePlacedAndTracked() throws Exception {
        String products = mvc.perform(get("/api/products")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode variant = json.readTree(products).get(0).get("variants").get(0);

        String order = """
                {"name":"Test","phone":"9876543210","address":"Bengaluru 560001","paymentMode":"COD",
                 "items":[{"variantId":%d,"quantity":1}]}""".formatted(variant.get("id").asLong());

        mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON).content(order))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.order.orderCode").value("LAD-1001"))
                .andExpect(jsonPath("$.order.deliveryFee").value(60));

        mvc.perform(get("/api/orders/track").param("q", "9876543210"))
                .andExpect(jsonPath("$[0].status").value("PLACED"));
    }

    @Test
    void adminEndpointsNeedLogin() throws Exception {
        mvc.perform(get("/api/admin/orders")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/admin/login").contentType(MediaType.APPLICATION_JSON).content("{\"pin\":\"1234\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty());
    }
}
