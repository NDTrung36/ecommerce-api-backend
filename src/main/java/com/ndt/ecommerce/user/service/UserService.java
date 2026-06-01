package com.ndt.ecommerce.user.service;

import com.ndt.ecommerce.common.exception.AccountNotActiveException;
import com.ndt.ecommerce.common.exception.ResourceNotFoundException;
import com.ndt.ecommerce.security.SecurityUtils;
import com.ndt.ecommerce.user.dto.request.UpdateUserProfileRequest;
import com.ndt.ecommerce.user.dto.response.UserProfileResponse;
import com.ndt.ecommerce.user.entity.User;
import com.ndt.ecommerce.user.enums.UserStatus;
import com.ndt.ecommerce.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserService {

    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public UserProfileResponse getMyProfile() {
        User user = getCurrentUserFromDb();
        validateActiveUser(user);
        return mapToUserProfileResponse(user);
    }

    @Transactional
    public UserProfileResponse updateMyProfile(UpdateUserProfileRequest request) {
        User user = getCurrentUserFromDb();
        validateActiveUser(user);

        // Update only allowed fields
        user.setFullName(request.getFullName());
        user.setPhoneNumber(request.getPhoneNumber());
        user.setAddress(request.getAddress());
        user.setAvatarUrl(request.getAvatarUrl());

        user = userRepository.save(user);

        log.info("User profile updated: userId={}", user.getId());

        return mapToUserProfileResponse(user);
    }

    private void validateActiveUser(User user) {
        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new AccountNotActiveException("Account is not active");
        }
    }

    /**
     * Loads the current authenticated user from the database.
     * Uses SecurityUtils to get the email from SecurityContext.
     */
    private User getCurrentUserFromDb() {
        String email = SecurityUtils.getCurrentUsername();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Current user not found"));
    }

    private UserProfileResponse mapToUserProfileResponse(User user) {
        List<String> roles = user.getRoles().stream()
                .map(role -> role.getName().name())
                .collect(Collectors.toList());

        return UserProfileResponse.builder()
                .id(user.getId())
                .email(user.getEmail())
                .fullName(user.getFullName())
                .phoneNumber(user.getPhoneNumber())
                .address(user.getAddress())
                .avatarUrl(user.getAvatarUrl())
                .status(user.getStatus().name())
                .roles(roles)
                .createdAt(user.getCreatedAt())
                .updatedAt(user.getUpdatedAt())
                .build();
    }
}
