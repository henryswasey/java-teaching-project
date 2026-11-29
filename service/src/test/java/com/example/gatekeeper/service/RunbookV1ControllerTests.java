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
        mvc.perform(get("/v1/runbooks/restart-service"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.owner").value("platform-team"));
    }

    @Test
    void returns404ForAnUnknownRunbook() throws Exception {
        mvc.perform(get("/v1/runbooks/does-not-exist"))
                .andExpect(status().isNotFound());
    }

    @Test
    void reportsHealthy() throws Exception {
        mvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }
}
