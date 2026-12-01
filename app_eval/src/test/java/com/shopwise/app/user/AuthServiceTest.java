package com.shopwise.app.user;

import static com.shopwise.app.fixtures.TestData.CUSTOMER_EMAIL;
import static com.shopwise.app.fixtures.TestData.HASHED_PASSWORD;
import static com.shopwise.app.fixtures.TestData.MERCHANT_EMAIL;
import static com.shopwise.app.fixtures.TestData.RAW_PASSWORD;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.web.server.ResponseStatusException;

import com.shopwise.app.dto.request.LoginRequest;
import com.shopwise.app.dto.request.RegisterRequest;
import com.shopwise.app.dto.response.RegisterResponse;
import com.shopwise.app.dto.response.TokenResponse;
import com.shopwise.app.entity.User;
import com.shopwise.app.exception.NotFoundException;
import com.shopwise.app.fixtures.TestData;
import com.shopwise.app.repository.UserRepository;
import com.shopwise.app.service.AuthService;

/** Unit tests of the user features (register, login, current user) – no Spring context. */
@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    private static final long EXPIRATION = 3600;

    @Mock private UserRepository userRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private AuthenticationManager authenticationManager;
    @Mock private JwtEncoder jwtEncoder;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(userRepository, passwordEncoder, authenticationManager, jwtEncoder, EXPIRATION);
    }

    // ---------- register ----------

    @Test
    void register_createsCustomerWithHashedPassword() {
        RegisterRequest request = TestData.registerRequest();
        UUID id = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();

        when(userRepository.existsByEmail(CUSTOMER_EMAIL)).thenReturn(false);
        when(passwordEncoder.encode(RAW_PASSWORD)).thenReturn(HASHED_PASSWORD);
        when(userRepository.saveAndFlush(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(id);
            u.setCreatedAt(now);
            return u;
        });

        RegisterResponse response = authService.register(request);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).saveAndFlush(captor.capture());
        User saved = captor.getValue();
        assertThat(saved.getName()).isEqualTo(request.name());
        assertThat(saved.getLastName()).isEqualTo(request.lastName());
        assertThat(saved.getEmail()).isEqualTo(CUSTOMER_EMAIL);
        assertThat(saved.getPassword()).isEqualTo(HASHED_PASSWORD).isNotEqualTo(RAW_PASSWORD);
        assertThat(saved.getRole()).isEqualTo(User.Role.CUSTOMER);
        assertThat(saved.getEarnedPoints()).isZero();

        assertThat(response.id()).isEqualTo(id);
        assertThat(response.email()).isEqualTo(CUSTOMER_EMAIL);
        assertThat(response.role()).isEqualTo(User.Role.CUSTOMER);
        assertThat(response.createdAt()).isEqualTo(now);
    }

    @Test
    void register_rejectsEmailAlreadyUsed() {
        RegisterRequest request = TestData.registerRequest();
        when(userRepository.existsByEmail(CUSTOMER_EMAIL)).thenReturn(true);

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode()).isEqualTo(HttpStatus.CONFLICT));

        verify(userRepository, never()).saveAndFlush(any());
    }

    // ---------- login ----------

    @Test
    void login_returnsBearerTokenWhenCredentialsAreValid() {
        var auth = UsernamePasswordAuthenticationToken.authenticated(
                MERCHANT_EMAIL, null, List.of(new SimpleGrantedAuthority("ROLE_MERCHANT")));
        when(authenticationManager.authenticate(any())).thenReturn(auth);
        Jwt jwt = Jwt.withTokenValue("signed-token").header("alg", "HS256").subject(MERCHANT_EMAIL).build();
        when(jwtEncoder.encode(any(JwtEncoderParameters.class))).thenReturn(jwt);

        TokenResponse response = authService.login(TestData.loginRequest());

        assertThat(response.accessToken()).isEqualTo("signed-token");
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.expiresIn()).isEqualTo(EXPIRATION);

        ArgumentCaptor<JwtEncoderParameters> captor = ArgumentCaptor.forClass(JwtEncoderParameters.class);
        verify(jwtEncoder).encode(captor.capture());
        var claims = captor.getValue().getClaims();
        assertThat(claims.getSubject()).isEqualTo(MERCHANT_EMAIL);
        assertThat(claims.getClaimAsStringList("roles")).containsExactly("ROLE_MERCHANT");
        assertThat(claims.getExpiresAt()).isEqualTo(claims.getIssuedAt().plusSeconds(EXPIRATION));
    }

    @Test
    void login_rejectsInvalidCredentials() {
        LoginRequest request = new LoginRequest(MERCHANT_EMAIL, "wrongPassword");
        when(authenticationManager.authenticate(any())).thenThrow(new BadCredentialsException("bad"));

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED));

        verify(jwtEncoder, never()).encode(any());
    }

    // ---------- me ----------

    @Test
    void me_returnsCurrentUser() {
        User user = TestData.merchantUser();
        when(userRepository.findByEmail(MERCHANT_EMAIL)).thenReturn(Optional.of(user));

        RegisterResponse response = authService.me(MERCHANT_EMAIL);

        assertThat(response.id()).isEqualTo(user.getId());
        assertThat(response.email()).isEqualTo(MERCHANT_EMAIL);
        assertThat(response.role()).isEqualTo(User.Role.MERCHANT);
        assertThat(response.createdAt()).isEqualTo(user.getCreatedAt());
    }

    @Test
    void me_throwsNotFoundWhenUserDoesNotExist() {
        when(userRepository.findByEmail(CUSTOMER_EMAIL)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.me(CUSTOMER_EMAIL)).isInstanceOf(NotFoundException.class);
    }
}
