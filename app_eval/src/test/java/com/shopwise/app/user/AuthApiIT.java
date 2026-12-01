package com.shopwise.app.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;

import javax.crypto.spec.SecretKeySpec;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import com.shopwise.app.entity.User;
import com.shopwise.app.repository.UserRepository;
import com.shopwise.app.support.IntegrationTest;

/** /api/auth: register, login, current user, and the JWT checks done by the security filters. */
class AuthApiIT extends IntegrationTest {

    private static final String EMAIL = "jane.doe@shopwise.com";

    @Autowired private UserRepository userRepository;
    @Autowired private JwtEncoder jwtEncoder;

    // ---------- register ----------

    @Test
    void register_returns201AndStoresACustomerWithHashedPassword() throws Exception {
        // When
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content("""
                        {"name": "Jane", "lastName": "Doe", "email": "%s", "password": "Password123!"}
                        """.formatted(EMAIL)))
                // Then: response
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.email").value(EMAIL))
                .andExpect(jsonPath("$.role").value("CUSTOMER"))
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andExpect(jsonPath("$.password").doesNotExist());

        // Then: database
        User saved = userRepository.findByEmail(EMAIL).orElseThrow();
        assertThat(saved.getRole()).isEqualTo(User.Role.CUSTOMER);
        assertThat(saved.getPassword()).isNotEqualTo("Password123!").startsWith("$2");
    }

    @Test
    void register_returns409WhenEmailIsAlreadyUsed() throws Exception {
        db.customer(EMAIL);

        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content("""
                        {"name": "Other", "lastName": "Person", "email": "%s", "password": "Password123!"}
                        """.formatted(EMAIL)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message", containsString(EMAIL)));

        assertThat(db.count("USERS")).isEqualTo(1);
    }

    @Test
    void register_returns400WithFieldErrorsWhenEmailIsInvalidAndPasswordTooShort() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content("""
                        {"name": "Jane", "lastName": "Doe", "email": "not-an-email", "password": "short"}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.path").value("/api/auth/register"))
                .andExpect(jsonPath("$.fieldErrors.email").value("Email must be a valid email address"))
                .andExpect(jsonPath("$.fieldErrors.password").value("Password must be at least 8 characters"));

        assertThat(db.count("USERS")).isZero();
    }

    @Test
    void register_returns400WhenBodyIsNotValidJson() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content("{\"name\": "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("Malformed request body")));
    }

    // ---------- login + me ----------

    @Test
    void login_returnsAJwtThatGivesAccessToTheCurrentUser() throws Exception {
        db.merchant(EMAIL, "12345678900011");

        String bearer = bearer(EMAIL);

        mvc.perform(get("/api/auth/me").header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(EMAIL))
                .andExpect(jsonPath("$.role").value("MERCHANT"));
    }

    @Test
    void login_returns401WhenPasswordIsWrong() throws Exception {
        db.customer(EMAIL);

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
                        {"email": "%s", "password": "WrongPassword!"}
                        """.formatted(EMAIL)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid email or password"))
                .andExpect(jsonPath("$.accessToken").doesNotExist());
    }

    // ---------- token checks (security filter chain) ----------

    @Test
    void me_returns401WhenNoTokenIsSent() throws Exception {
        mvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Bearer"))
                .andExpect(jsonPath("$.message", containsString("Authentication required")));
    }

    @Test
    void me_returns401WhenTokenIsExpired() throws Exception {
        db.customer(EMAIL);
        Instant past = Instant.now().minusSeconds(7200);
        String expired = jwtEncoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(),
                JwtClaimsSet.builder().issuer("shopwise").subject(EMAIL)
                        .issuedAt(past).expiresAt(past.plusSeconds(3600))
                        .claim("roles", List.of("ROLE_CUSTOMER")).build()))
                .getTokenValue();

        mvc.perform(get("/api/auth/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + expired))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message", containsString("Invalid or expired token")));
    }

    @Test
    void me_returns401WhenTokenIsSignedWithAnotherKey() throws Exception {
        db.customer(EMAIL);
        var otherKey = new SecretKeySpec(
                "another-secret-key-that-is-32-bytes!!".getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        Instant now = Instant.now();
        String forged = NimbusJwtEncoder.withSecretKey(otherKey).algorithm(MacAlgorithm.HS256).build()
                .encode(JwtEncoderParameters.from(
                        JwsHeader.with(MacAlgorithm.HS256).build(),
                        JwtClaimsSet.builder().issuer("shopwise").subject(EMAIL)
                                .issuedAt(now).expiresAt(now.plusSeconds(3600))
                                .claim("roles", List.of("ROLE_ADMIN")).build()))
                .getTokenValue();

        mvc.perform(get("/api/auth/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + forged))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message", containsString("Invalid or expired token")));
    }
}
