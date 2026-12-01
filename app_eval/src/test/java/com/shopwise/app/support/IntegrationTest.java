package com.shopwise.app.support;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import com.jayway.jsonpath.JsonPath;

/**
 * Base class of the integration tests: real Spring configuration, real security filters,
 * real JSON serialisation and the dedicated H2 test database (src/test/resources/application.properties).
 *
 * Every subclass shares the same Spring context (started once).
 * Isolation: no test transaction (so commits, rollbacks and constraints behave as in production);
 * instead every table is emptied before each test.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(DbSeeder.class)
public abstract class IntegrationTest {

    @Autowired
    protected MockMvc mvc;

    @Autowired
    protected DbSeeder db;

    @BeforeEach
    void startFromAnEmptyDatabase() {
        db.clean();
    }

    /** Logs in through the real endpoint and returns the "Authorization" header value. */
    protected String bearer(String email) throws Exception {
        String body = mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "%s", "password": "%s"}
                                """.formatted(email, DbSeeder.RAW_PASSWORD)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return "Bearer " + JsonPath.read(body, "$.accessToken");
    }
}
