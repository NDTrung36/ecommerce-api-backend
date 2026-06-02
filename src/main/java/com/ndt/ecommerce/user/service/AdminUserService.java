package com.ndt.ecommerce.user.service;

import com.ndt.ecommerce.common.exception.BadRequestException;
import com.ndt.ecommerce.common.exception.ResourceNotFoundException;
import com.ndt.ecommerce.common.response.PageResponse;
import com.ndt.ecommerce.role.enums.RoleName;
import com.ndt.ecommerce.security.SecurityUtils;
import com.ndt.ecommerce.user.dto.response.AdminUserResponse;
import com.ndt.ecommerce.user.entity.User;
import com.ndt.ecommerce.user.enums.UserStatus;
import com.ndt.ecommerce.user.repository.UserRepository;
import com.ndt.ecommerce.user.specification.UserSpecification;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class AdminUserService {

    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public PageResponse<AdminUserResponse> getAdminUsers(String keyword, UserStatus status, RoleName roleName, int page, int size, String sortBy, String sortDirection) {
        Sort sort = Sort.by(Sort.Direction.fromString(sortDirection), sortBy);
        Pageable pageable = PageRequest.of(page, size, sort);

        Specification<User> spec = UserSpecification.buildSpecification(keyword, status, roleName);
        Page<User> userPage = userRepository.findAll(spec, pageable);

        List<AdminUserResponse> content = userPage.getContent().stream()
                .map(this::mapToAdminUserResponse)
                .collect(Collectors.toList());

        return PageResponse.<AdminUserResponse>builder()
                .content(content)
                .page(userPage.getNumber())
                .size(userPage.getSize())
                .totalElements(userPage.getTotalElements())
                .totalPages(userPage.getTotalPages())
                .last(userPage.isLast())
                .build();
    }

    @Transactional(readOnly = true)
    public AdminUserResponse getAdminUserById(Long userId) {
        User user = getUserById(userId);
        return mapToAdminUserResponse(user);
    }

    @Transactional
    public AdminUserResponse lockUser(Long userId) {
        User user = getUserById(userId);

        if (isCurrentUser(userId)) {
            throw new BadRequestException("Cannot lock yourself");
        }

        if (user.getStatus() == UserStatus.DELETED) {
            throw new BadRequestException("Cannot lock deleted user");
        }
        
        if (user.getStatus() == UserStatus.LOCKED) {
            return mapToAdminUserResponse(user);
        }

        user.setStatus(UserStatus.LOCKED);
        User savedUser = userRepository.save(user);
        
        return mapToAdminUserResponse(savedUser);
    }

    @Transactional
    public AdminUserResponse unlockUser(Long userId) {
        User user = getUserById(userId);

        if (user.getStatus() == UserStatus.DELETED) {
            throw new BadRequestException("Cannot unlock deleted user");
        }

        if (user.getStatus() == UserStatus.ACTIVE) {
            return mapToAdminUserResponse(user);
        }

        user.setStatus(UserStatus.ACTIVE);
        User savedUser = userRepository.save(user);

        return mapToAdminUserResponse(savedUser);
    }

    @Transactional
    public void deleteUser(Long userId) {
        User user = getUserById(userId);

        if (isCurrentUser(userId)) {
            throw new BadRequestException("Cannot delete yourself");
        }

        if (user.getStatus() == UserStatus.DELETED) {
            throw new BadRequestException("User already deleted");
        }

        user.setStatus(UserStatus.DELETED);
        user.setDeletedAt(LocalDateTime.now());
        user.setEmail(user.getEmail() + "_deleted_" + System.currentTimeMillis());
        
        userRepository.save(user);
    }

    private User getUserById(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private boolean isCurrentUser(Long userId) {
        return SecurityUtils.getCurrentUserId().equals(userId);
    }

    private AdminUserResponse mapToAdminUserResponse(User user) {
        List<String> roleNames = user.getRoles().stream()
                .map(role -> role.getName().name())
                .collect(Collectors.toList());

        return AdminUserResponse.builder()
                .id(user.getId())
                .email(user.getEmail())
                .fullName(user.getFullName())
                .phoneNumber(user.getPhoneNumber())
                .address(user.getAddress())
                .avatarUrl(user.getAvatarUrl())
                .status(user.getStatus().name())
                .roles(roleNames)
                .createdAt(user.getCreatedAt())
                .updatedAt(user.getUpdatedAt())
                .deletedAt(user.getDeletedAt())
                .build();
    }
}
