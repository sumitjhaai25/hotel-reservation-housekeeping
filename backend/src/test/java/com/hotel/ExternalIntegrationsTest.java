package com.hotel;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class ExternalIntegrationsTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void returnsIntegrationStatusWithoutLeakingSecrets() throws Exception {
        mockMvc.perform(get("/api/integrations/status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.weatherEnabled").value(true))
                .andExpect(jsonPath("$.holidaysEnabled").value(true))
                .andExpect(jsonPath("$.currencyEnabled").value(true))
                .andExpect(jsonPath("$.geocodingEnabled").value(true))
                .andExpect(jsonPath("$.emailConfigured").value(false))
                .andExpect(jsonPath("$.smsConfigured").value(false))
                .andExpect(jsonPath("$.emailProvider").value("Gmail SMTP / Resend"))
                .andExpect(jsonPath("$.smsProvider").value("Twilio"));
    }

    @Test
    void returnsEmptyAddressListForShortQuery() throws Exception {
        mockMvc.perform(get("/api/integrations/addresses").param("q", "ab"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }
}
