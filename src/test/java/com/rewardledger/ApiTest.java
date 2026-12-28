package com.rewardledger;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import com.jayway.jsonpath.JsonPath;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/** Drives the API over HTTP: JSON, validation, status codes and who may call what. */
@AutoConfigureMockMvc
class ApiTest extends IntegrationTest {

    private static final RequestPostProcessor STAFF = httpBasic("admin", "admin123");

    @Autowired
    MockMvc mvc;

    @Test
    void fullCustomerJourney() throws Exception {
        String email = UUID.randomUUID() + "@example.com";
        RequestPostProcessor customer = httpBasic(email, "password123");

        postJson("/api/customers", """
                {"name": "Asha", "email": "%s", "password": "password123"}""".formatted(email), null)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.password").doesNotExist());

        postJson("/api/admin/purchases", """
                {"customerEmail": "%s", "orderId": "%s", "amount": 2500.00}"""
                .formatted(email, UUID.randomUUID()), STAFF)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.points").value(250));

        String voucherJson = postJson("/api/admin/vouchers", """
                {"name": "Movie ticket", "description": "One free ticket", "pointsCost": 200,
                 "quantity": 10, "maxPerCustomer": 1, "expiresAt": "2099-01-01T00:00:00Z"}""", STAFF)
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Integer voucherId = JsonPath.read(voucherJson, "$.id");

        String claimJson = mvc.perform(post("/api/vouchers/{id}/claims", voucherId)
                        .with(customer).header("Idempotency-Key", "click-1"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String code = JsonPath.read(claimJson, "$.code");

        mvc.perform(get("/api/me/wallet").with(customer))
                .andExpect(jsonPath("$.balance").value(50))
                .andExpect(jsonPath("$.tier").value("BRONZE"));
        mvc.perform(get("/api/me/transactions").with(customer))
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.content[0].points").value(-200));

        mvc.perform(post("/api/admin/claims/{code}/redeem", code).with(STAFF))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REDEEMED"));
        mvc.perform(get("/api/me/claims").with(customer))
                .andExpect(jsonPath("$.content[0].voucherName").value("Movie ticket"));
    }

    @Test
    void invalidInputListsEveryBadField() throws Exception {
        postJson("/api/customers", """
                {"name": "", "email": "not-an-email", "password": "short"}""", null)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").exists())
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.password").exists());
    }

    @Test
    void passwordTooLongForBcryptIsABadRequest() throws Exception {
        postJson("/api/customers", """
                {"name": "A", "email": "a@example.com", "password": "%s"}""".formatted("\u00e9".repeat(60)), null)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.password").exists());
    }

    @Test
    void duplicateEmailIsRejected() throws Exception {
        postJson("/api/customers", """
                {"name": "Copy", "email": "%s", "password": "password123"}""".formatted(newCustomer().email()), null)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("EMAIL_ALREADY_REGISTERED"));
    }

    @Test
    void rolesAreEnforced() throws Exception {
        RequestPostProcessor customer = httpBasic(newCustomer().email(), "password123");

        mvc.perform(get("/api/vouchers")).andExpect(status().isOk());
        mvc.perform(get("/api/me/wallet")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/admin/customers/1/audit").with(customer)).andExpect(status().isForbidden());
    }

    @Test
    void badRequestsGetClientErrorsNotServerErrors() throws Exception {
        RequestPostProcessor customer = httpBasic(newCustomer().email(), "password123");
        Long voucherId = newVoucher(10, 1, 1).getId();

        mvc.perform(get("/api/vouchers/999999999")).andExpect(status().isNotFound());
        mvc.perform(get("/api/vouchers?size=1000")).andExpect(status().isBadRequest());
        mvc.perform(post("/api/vouchers/{id}/claims", voucherId).with(customer)).andExpect(status().isBadRequest());
        mvc.perform(post("/api/vouchers/{id}/claims", voucherId).with(customer).header("Idempotency-Key", "k"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INSUFFICIENT_POINTS"));
    }

    private ResultActions postJson(String url, String json, RequestPostProcessor user) throws Exception {
        var request = post(url).contentType(MediaType.APPLICATION_JSON).content(json);
        return mvc.perform(user == null ? request : request.with(user));
    }
}
