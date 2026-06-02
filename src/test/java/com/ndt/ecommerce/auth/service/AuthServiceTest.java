package com.ndt.ecommerce.auth.service;

import com.ndt.ecommerce.auth.dto.request.LoginRequest;
import com.ndt.ecommerce.auth.dto.request.RegisterRequest;
import com.ndt.ecommerce.auth.dto.response.AuthResponse;
import com.ndt.ecommerce.auth.dto.response.AuthUserResponse;
import com.ndt.ecommerce.cart.repository.CartRepository;
import com.ndt.ecommerce.common.exception.AccountNotActiveException;
import com.ndt.ecommerce.common.exception.EmailAlreadyExistsException;
import com.ndt.ecommerce.common.exception.InvalidCredentialsException;
import com.ndt.ecommerce.role.entity.Role;
import com.ndt.ecommerce.role.enums.RoleName;
import com.ndt.ecommerce.role.repository.RoleRepository;
import com.ndt.ecommerce.security.jwt.JwtTokenProvider;
import com.ndt.ecommerce.user.entity.User;
import com.ndt.ecommerce.user.enums.UserStatus;
import com.ndt.ecommerce.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class AuthServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private RoleRepository roleRepository;
    @Mock
    private CartRepository cartRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private JwtTokenProvider jwtTokenProvider;

    @InjectMocks
    private AuthService authService;

    private RegisterRequest registerRequest;
    private LoginRequest loginRequest;
    private User testUser;
    private Role testRole;

    @BeforeEach
    void setUp() {
        registerRequest = new RegisterRequest();
        registerRequest.setEmail("test@gmail.com");
        registerRequest.setPassword("password123");
        registerRequest.setFullName("Test User");
        registerRequest.setPhoneNumber("0123456789");

        loginRequest = new LoginRequest();
        loginRequest.setEmail("test@gmail.com");
        loginRequest.setPassword("password123");

        testRole = new Role();
        testRole.setId(1L);
        testRole.setName(RoleName.ROLE_USER);

        testUser = User.builder()
                .email("test@gmail.com")
                .passwordHash("hashedPassword")
                .fullName("Test User")
                .phoneNumber("0123456789")
                .status(UserStatus.ACTIVE)
                .roles(Set.of(testRole))
                .build();
        testUser.setId(1L);
    }

    @Test
    void register_success_shouldCreateUserWithRoleUserAndCart() {
        when(userRepository.existsByEmail(anyString())).thenReturn(false);
        when(roleRepository.findByName(RoleName.ROLE_USER)).thenReturn(Optional.of(testRole));
        when(passwordEncoder.encode(anyString())).thenReturn("hashedPassword");
        when(userRepository.save(any(User.class))).thenReturn(testUser);

        AuthUserResponse response = authService.register(registerRequest);

        assertThat(response).isNotNull();
        assertThat(response.getEmail()).isEqualTo("test@gmail.com");
        assertThat(response.getRoles()).contains("ROLE_USER");

        verify(userRepository).save(any(User.class));
        verify(cartRepository).save(any());
    }

    @Test
    void register_duplicateEmail_shouldThrowEmailAlreadyExistsException() {
        when(userRepository.existsByEmail(anyString())).thenReturn(true);

        assertThrows(EmailAlreadyExistsException.class, () -> authService.register(registerRequest));
    }

    @Test
    void login_success_shouldReturnAccessToken() {
        when(userRepository.findByEmail(anyString())).thenReturn(Optional.of(testUser));
        when(passwordEncoder.matches(anyString(), anyString())).thenReturn(true);
        when(jwtTokenProvider.generateToken(any())).thenReturn("mocked.jwt.token");
        when(jwtTokenProvider.getExpirationMs()).thenReturn(86400000L);

        AuthResponse response = authService.login(loginRequest);

        assertThat(response).isNotNull();
        assertThat(response.getAccessToken()).isEqualTo("mocked.jwt.token");
        assertThat(response.getUser().getEmail()).isEqualTo("test@gmail.com");
    }

    @Test
    void login_wrongPassword_shouldThrowInvalidCredentialsException() {
        when(userRepository.findByEmail(anyString())).thenReturn(Optional.of(testUser));
        when(passwordEncoder.matches(anyString(), anyString())).thenReturn(false);

        assertThrows(InvalidCredentialsException.class, () -> authService.login(loginRequest));
    }

    @Test
    void login_lockedUser_shouldThrowAccountNotActiveException() {
        testUser.setStatus(UserStatus.LOCKED);
        when(userRepository.findByEmail(anyString())).thenReturn(Optional.of(testUser));

        assertThrows(AccountNotActiveException.class, () -> authService.login(loginRequest));
    }
}
