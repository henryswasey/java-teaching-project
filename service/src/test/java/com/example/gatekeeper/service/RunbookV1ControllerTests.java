package com.example.gatekeeper.service;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

// These tests check the API contract without opening a real network port.
@SpringBootTest
@AutoConfigureMockMvc
class RunbookV1ControllerTests {

    @Autowired
    private MockMvc mvc;

    @Test
    void returnsAKnownRunbook() throws Exception {
        mvc.perform(get("/v1/runbooks/restart-service").header("X-Account-Id", "acct-100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.owner").value("platform-team"))
                .andExpect(jsonPath("$.ownerTeam").doesNotExist());
    }

    @Test
    void returns404ForAnUnknownRunbook() throws Exception {
        mvc.perform(get("/v1/runbooks/does-not-exist").header("X-Account-Id", "acct-100"))
                .andExpect(status().isNotFound());
    }

    // Check the message text too: a status code alone would not prove it reaches callers.
    @Test
    void returns422WhenTheAccountHeaderIsMissing() throws Exception {
        mvc.perform(get("/v1/runbooks/restart-service"))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.message").value("missing claim: accountId (header X-Account-Id)"));
    }

    @Test
    void returns422WhenTheAccountHeaderIsBlank() throws Exception {
        mvc.perform(get("/v1/runbooks/restart-service").header("X-Account-Id", "  "))
                .andExpect(status().is(422));
    }

    // The health check needs no identity: the next test sends no header.
    @Test
    void reportsHealthy() throws Exception {
        mvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }
}
