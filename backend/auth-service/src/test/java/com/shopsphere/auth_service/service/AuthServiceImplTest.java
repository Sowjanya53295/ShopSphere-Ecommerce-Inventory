package com.shopsphere.auth_service.service;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.shopsphere.auth_service.dto.AuthResponse;
import com.shopsphere.auth_service.dto.LoginRequest;
import com.shopsphere.auth_service.dto.RegisterRequest;
import com.shopsphere.auth_service.entity.User;
import com.shopsphere.auth_service.repository.UserRepository;
import com.shopsphere.auth_service.security.JwtService;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthServiceImpl authService;

    @Test
    void registerShouldSaveValidCustomer() {
        RegisterRequest request = new RegisterRequest();
        request.setFullName(" Sowjanya ");
        request.setEmail(" SOWJANYA@EXAMPLE.COM ");
        request.setPassword("password123");

        when(userRepository.existsByEmail("sowjanya@example.com"))
                .thenReturn(false);
        when(passwordEncoder.encode("password123"))
                .thenReturn("encoded-password");

        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            user.setId(10L);
            return user;
        });

        AuthResponse response = authService.register(request);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());

        User savedUser = captor.getValue();

        assertEquals("Sowjanya", savedUser.getFullName());
        assertEquals("sowjanya@example.com", savedUser.getEmail());
        assertEquals("encoded-password", savedUser.getPassword());
        assertEquals("CUSTOMER", savedUser.getRole());

        assertEquals("User registered successfully", response.getMessage());
        assertNull(response.getToken());
        assertEquals(10L, response.getUserId());
        assertEquals("sowjanya@example.com", response.getEmail());
        assertEquals("CUSTOMER", response.getRole());

        verify(passwordEncoder).encode("password123");
    }

    @Test
    void registerShouldRejectDuplicateEmail() {
        RegisterRequest request = new RegisterRequest();
        request.setFullName("Sowjanya");
        request.setEmail("sowjanya@example.com");
        request.setPassword("password123");

        when(userRepository.existsByEmail("sowjanya@example.com"))
                .thenReturn(true);

        assertThrows(
                IllegalArgumentException.class,
                () -> authService.register(request)
        );

        verify(userRepository, never()).save(any(User.class));
        verify(passwordEncoder, never()).encode(any());
    }

    @Test
    void registerShouldRejectMissingFields() {
        RegisterRequest request = new RegisterRequest();
        request.setFullName(" ");
        request.setEmail("sowjanya@example.com");
        request.setPassword("password123");

        assertThrows(
                IllegalArgumentException.class,
                () -> authService.register(request)
        );

        verifyNoInteractions(userRepository, passwordEncoder);
    }

    @Test
    void loginShouldReturnTokenForValidCredentials() {
        LoginRequest request = new LoginRequest();
        request.setEmail(" SOWJANYA@EXAMPLE.COM ");
        request.setPassword("password123");

        User user = new User();
        user.setId(10L);
        user.setFullName("Sowjanya");
        user.setEmail("sowjanya@example.com");
        user.setRole("CUSTOMER");

        when(userRepository.findByEmail("sowjanya@example.com"))
                .thenReturn(Optional.of(user));
        when(jwtService.generateToken("sowjanya@example.com", "CUSTOMER"))
                .thenReturn("test-jwt-token");

        AuthResponse response = authService.login(request);

        assertEquals("Login successful", response.getMessage());
        assertEquals("test-jwt-token", response.getToken());
        assertEquals(10L, response.getUserId());
        assertEquals("Sowjanya", response.getName());
        assertEquals("sowjanya@example.com", response.getEmail());
        assertEquals("CUSTOMER", response.getRole());

        ArgumentCaptor<UsernamePasswordAuthenticationToken> captor =
                ArgumentCaptor.forClass(UsernamePasswordAuthenticationToken.class);

        verify(authenticationManager).authenticate(captor.capture());

        assertEquals("sowjanya@example.com", captor.getValue().getPrincipal());
        assertEquals("password123", captor.getValue().getCredentials());

        verify(jwtService).generateToken("sowjanya@example.com", "CUSTOMER");
    }

    @Test
    void loginShouldRejectInvalidCredentials() {
        LoginRequest request = new LoginRequest();
        request.setEmail("sowjanya@example.com");
        request.setPassword("wrong-password");

        when(authenticationManager.authenticate(
                any(UsernamePasswordAuthenticationToken.class)))
                .thenThrow(new BadCredentialsException("Bad credentials"));

        assertThrows(
                BadCredentialsException.class,
                () -> authService.login(request)
        );

        verify(userRepository, never()).findByEmail(any());
        verifyNoInteractions(jwtService);
    }

    @Test
    void loginShouldRejectMissingUserAfterAuthentication() {
        LoginRequest request = new LoginRequest();
        request.setEmail("missing@example.com");
        request.setPassword("password123");

        when(userRepository.findByEmail("missing@example.com"))
                .thenReturn(Optional.empty());

        assertThrows(
                BadCredentialsException.class,
                () -> authService.login(request)
        );

        verifyNoInteractions(jwtService);
    }

    @Test
    void loginShouldRejectBlankFields() {
        LoginRequest request = new LoginRequest();
        request.setEmail("sowjanya@example.com");
        request.setPassword(" ");

        assertThrows(
                IllegalArgumentException.class,
                () -> authService.login(request)
        );

        verifyNoInteractions(
                authenticationManager,
                userRepository,
                jwtService
        );
    }
}
