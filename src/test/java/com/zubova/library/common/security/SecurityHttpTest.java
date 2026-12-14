package com.zubova.library.common.security;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:security_test",
        "spring.liquibase.contexts="
})
@AutoConfigureMockMvc
@ActiveProfiles("dev")
@TestPropertySource("classpath:security-test.properties")
class SecurityHttpTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void unauthenticatedRequestReturnsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/books"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void invalidPasswordReturnsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/books")
                        .with(httpBasic("librarian", "wrong-password")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void librarianCanReadBooks() throws Exception {
        mockMvc.perform(get("/api/books")
                        .with(httpBasic("librarian", "test-librarian-password")))
                .andExpect(status().isOk());
    }

    @Test
    void librarianCannotDeleteBooks() throws Exception {
        Cookie csrfCookie = getCsrfCookie("librarian", "test-librarian-password");

        mockMvc.perform(delete("/api/books/{id}", Long.MAX_VALUE)
                        .with(httpBasic("librarian", "test-librarian-password"))
                        .cookie(csrfCookie)
                        .header("X-XSRF-TOKEN", csrfCookie.getValue()))
                .andExpect(status().isForbidden());
    }

    @Test
    void librarianCannotAccessActuator() throws Exception {
        mockMvc.perform(get("/actuator/health")
                        .with(httpBasic("librarian", "test-librarian-password")))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminCanAccessActuator() throws Exception {
        mockMvc.perform(get("/actuator/health")
                        .with(httpBasic("admin", "test-admin-password")))
                .andExpect(status().isOk());
    }

    @Test
    void adminCannotDeleteBooksWithoutCsrfToken() throws Exception {
        mockMvc.perform(delete("/api/books/{id}", Long.MAX_VALUE)
                        .with(httpBasic("admin", "test-admin-password")))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminCanDeleteBooksWithValidCsrfToken() throws Exception {
        Cookie csrfCookie = getCsrfCookie("admin", "test-admin-password");

        mockMvc.perform(delete("/api/books/{id}", Long.MAX_VALUE)
                        .with(httpBasic("admin", "test-admin-password"))
                        .cookie(csrfCookie)
                        .header("X-XSRF-TOKEN", csrfCookie.getValue()))
                .andExpect(status().isNotFound());
    }

    private Cookie getCsrfCookie(String username, String password) throws Exception {
        Cookie csrfCookie = mockMvc.perform(get("/api/books")
                        .with(httpBasic(username, password)))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getCookie("XSRF-TOKEN");

        assertNotNull(csrfCookie);
        return csrfCookie;
    }

}