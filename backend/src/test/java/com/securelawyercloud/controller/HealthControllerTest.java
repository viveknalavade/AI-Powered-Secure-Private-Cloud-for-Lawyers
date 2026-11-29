package com.securelawyercloud.controller;

import com.securelawyercloud.service.DatabaseHealthService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class HealthControllerTest {
    private DatabaseHealthService database;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        database = mock(DatabaseHealthService.class);
        mvc = MockMvcBuilders.standaloneSetup(new HealthController(database)).build();
    }

    @Test
    void returnsExactContractWhenDatabaseResponds() throws Exception {
        when(database.isAvailable()).thenReturn(true);
        mvc.perform(get("/api/health"))
            .andExpect(status().isOk())
            .andExpect(header().string("Cache-Control", "no-store"))
            .andExpect(content().json("""
                {"status":"UP","message":"Secure Lawyer Cloud Backend is running"}
                """, true));
        verify(database).isAvailable();
    }

    @Test
    void returnsUnavailableWithoutLeakingDatabaseErrors() throws Exception {
        when(database.isAvailable()).thenThrow(new DataAccessResourceFailureException("private connection details"));
        mvc.perform(get("/api/health"))
            .andExpect(status().isServiceUnavailable())
            .andExpect(content().json("""
                {"status":"DOWN","message":"Database connection is unavailable"}
                """, true));
    }

    @Test
    void unexpectedQueryResultIsNotReportedAsHealthy() throws Exception {
        when(database.isAvailable()).thenReturn(false);
        mvc.perform(get("/api/health"))
            .andExpect(status().isServiceUnavailable());
    }
}
