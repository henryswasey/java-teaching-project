package com.example.gatekeeper.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
class ApiVersionTests {

    private static final String LINK = "</v2/runbooks/restart-service>; rel=\"successor-version\"";

    @Autowired
    private MockMvc mvc;

    private ResultActions read(String path) throws Exception {
        return mvc.perform(get(path).header("X-Account-Id", "acct-100"));
    }

    private static void expectRetirementNotice(ResultActions result) throws Exception {
        result.andExpect(header().string("Deprecation", "@1795910400"))
                .andExpect(header().string("Sunset", "Mon, 31 May 2027 23:59:59 GMT"));
    }

    @Test
    void v2UsesTheRenamedField() throws Exception {
        read("/v2/runbooks/restart-service")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ownerTeam").value("platform-team"))
                .andExpect(jsonPath("$.owner").doesNotExist());
    }

    @Test
    void v2HasNoRetirementNotice() throws Exception {
        read("/v2/runbooks/restart-service")
                .andExpect(header().doesNotExist("Deprecation"))
                .andExpect(header().doesNotExist("Sunset"));
    }

    @Test
    void v1AnnouncesItsRetirementAndReplacement() throws Exception {
        ResultActions result = read("/v1/runbooks/restart-service").andExpect(status().isOk());
        expectRetirementNotice(result);
        result.andExpect(header().string("Link", LINK));
    }

    @Test
    void v1ErrorsCarryTheNoticeToo() throws Exception {
        expectRetirementNotice(read("/v1/runbooks/does-not-exist").andExpect(status().isNotFound()));
        expectRetirementNotice(mvc.perform(get("/v1/runbooks/restart-service")).andExpect(status().is(422)));
    }

    @Test
    void v2AlsoRequiresTheAccountHeader() throws Exception {
        mvc.perform(get("/v2/runbooks/restart-service")).andExpect(status().is(422));
    }

    // The standard does not allow a sunset earlier than the deprecation.
    @Test
    void sunsetComesAfterDeprecation() {
        assertThat(V1DeprecationInterceptor.SUNSET_ON).isAfter(V1DeprecationInterceptor.DEPRECATED_ON);
    }
}
