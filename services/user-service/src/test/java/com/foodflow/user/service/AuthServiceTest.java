package com.foodflow.user.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.foodflow.user.config.JwtProperties;
import com.foodflow.user.domain.Role;
import com.foodflow.user.domain.User;
import com.foodflow.user.dto.AuthDtos.LoginRequest;
import com.foodflow.user.dto.AuthDtos.RegisterRequest;
import com.foodflow.user.exception.ApiException;
import com.foodflow.user.repository.RefreshTokenRepository;
import com.foodflow.user.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    UserRepository users;

    @Mock
    RefreshTokenRepository refreshTokens;

    @Mock
    JwtService jwtService;

    private final PasswordEncoder encoder = new BCryptPasswordEncoder();
    private final JwtProperties props = new JwtProperties("unused", "test", 15, 7);

    private AuthService service() {
        return new AuthService(users, refreshTokens, encoder, jwtService, props);
    }

    @Test
    void registerStoresHashedPasswordNotPlainText() {
        when(users.existsByEmailIgnoreCase("a@x.com")).thenReturn(false);

        service().register(new RegisterRequest(
                "A@x.com", "S3cret-pass", "Asha", Role.CUSTOMER
        ));

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(users).saveAndFlush(saved.capture());

        assertThat(saved.getValue().getEmail()).isEqualTo("a@x.com");
        assertThat(saved.getValue().getPasswordHash()).isNotEqualTo("S3cret-pass");
        assertThat(encoder.matches(
                "S3cret-pass", saved.getValue().getPasswordHash()
        )).isTrue();
    }

    @Test
    void registerRejectsDuplicateEmail() {
        when(users.existsByEmailIgnoreCase("a@x.com")).thenReturn(true);

        assertThatThrownBy(() -> service().register(new RegisterRequest(
                "a@x.com", "S3cret-pass", "Asha", Role.CUSTOMER
        )))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.CONFLICT));

        verify(users, never()).saveAndFlush(any());
    }

    @Test
    void registerRejectsAdminRole() {
        assertThatThrownBy(() -> service().register(new RegisterRequest(
                "root@x.com", "S3cret-pass", "Root", Role.ADMIN
        )))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.FORBIDDEN));

        verify(users, never()).saveAndFlush(any());
    }

    @Test
    void loginRejectsUnknownEmail() {
        when(users.findByEmailIgnoreCase("missing@x.com"))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service().login(
                new LoginRequest("missing@x.com", "S3cret-pass")
        ))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED));
    }
}
