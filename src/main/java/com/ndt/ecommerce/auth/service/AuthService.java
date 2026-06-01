package com.ndt.ecommerce.auth.service;

import com.ndt.ecommerce.auth.dto.request.LoginRequest;
import com.ndt.ecommerce.auth.dto.request.RegisterRequest;
import com.ndt.ecommerce.auth.dto.response.AuthResponse;
import com.ndt.ecommerce.auth.dto.response.AuthUserResponse;
import com.ndt.ecommerce.cart.entity.Cart;
import com.ndt.ecommerce.cart.repository.CartRepository;
import com.ndt.ecommerce.common.exception.AccountNotActiveException;
import com.ndt.ecommerce.common.exception.EmailAlreadyExistsException;
import com.ndt.ecommerce.common.exception.InvalidCredentialsException;
import com.ndt.ecommerce.role.entity.Role;
import com.ndt.ecommerce.role.enums.RoleName;
import com.ndt.ecommerce.role.repository.RoleRepository;
import com.ndt.ecommerce.security.CustomUserDetails;
import com.ndt.ecommerce.security.jwt.JwtTokenProvider;
import com.ndt.ecommerce.user.entity.User;
import com.ndt.ecommerce.user.enums.UserStatus;
import com.ndt.ecommerce.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final CartRepository cartRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;

    @Transactional
    public AuthUserResponse register(RegisterRequest request) {
        // Check if email already exists
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new EmailAlreadyExistsException("Email already exists");
        }

        // Find ROLE_USER
        Role userRole = roleRepository.findByName(RoleName.ROLE_USER)
                .orElseThrow(() -> new RuntimeException(
                        "System error: Default role ROLE_USER not found. Please contact administrator."));

        // Create user
        User user = User.builder()
                .email(request.getEmail())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .fullName(request.getFullName())
                .phoneNumber(request.getPhoneNumber())
                .status(UserStatus.ACTIVE)
                .roles(Set.of(userRole))
                .build();

        user = userRepository.save(user);

        // Create empty cart for user
        Cart cart = Cart.builder()
                .user(user)
                .build();
        cartRepository.save(cart);

        log.info("New user registered: {}", user.getEmail());

        return mapToAuthUserResponse(user);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        // Find user by email
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new InvalidCredentialsException("Invalid email or password"));

        // Check if account is active
        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new AccountNotActiveException("Account is not active");
        }

        // Verify password
        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new InvalidCredentialsException("Invalid email or password");
        }

        // Generate JWT token
        CustomUserDetails userDetails = new CustomUserDetails(user);
        String accessToken = jwtTokenProvider.generateToken(userDetails);

        return AuthResponse.builder()
                .accessToken(accessToken)
                .tokenType("Bearer")
                .expiresIn(jwtTokenProvider.getExpirationMs())
                .user(mapToAuthUserResponse(user))
                .build();
    }

    @Transactional(readOnly = true)
    public AuthUserResponse getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !(authentication.getPrincipal() instanceof CustomUserDetails userDetails)) {
            throw new InvalidCredentialsException("Unauthenticated");
        }
        User user = userRepository.findByEmail(userDetails.getEmail())
                .orElseThrow(() -> new RuntimeException("User not found"));

        return mapToAuthUserResponse(user);
    }

    private AuthUserResponse mapToAuthUserResponse(User user) {
        List<String> roles = user.getRoles().stream()
                .map(role -> role.getName().name())
                .collect(Collectors.toList());

        return AuthUserResponse.builder()
                .id(user.getId())
                .email(user.getEmail())
                .fullName(user.getFullName())
                .phoneNumber(user.getPhoneNumber())
                .status(user.getStatus().name())
                .roles(roles)
                .build();
    }
}
