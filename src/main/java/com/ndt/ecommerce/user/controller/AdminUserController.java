package com.ndt.ecommerce.user.controller;

import com.ndt.ecommerce.common.response.ApiResponse;
import com.ndt.ecommerce.common.response.PageResponse;
import com.ndt.ecommerce.role.enums.RoleName;
import com.ndt.ecommerce.user.dto.response.AdminUserResponse;
import com.ndt.ecommerce.user.enums.UserStatus;
import com.ndt.ecommerce.user.service.AdminUserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/users")
@RequiredArgsConstructor
@Tag(name = "Admin Users")
@SecurityRequirement(name = "bearerAuth")
public class AdminUserController {

    private final AdminUserService adminUserService;

    @GetMapping
    @Operation(summary = "Get admin users")
    public ResponseEntity<ApiResponse<PageResponse<AdminUserResponse>>> getAdminUsers(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) UserStatus status,
            @RequestParam(required = false) RoleName roleName,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDirection) {

        // Validate pagination/sorting
        page = Math.max(0, page);
        size = size <= 0 ? 10 : Math.min(size, 100);

        List<String> allowedSortFields = List.of("id", "email", "fullName", "status", "createdAt", "updatedAt");
        if (!allowedSortFields.contains(sortBy)) {
            sortBy = "createdAt";
        }

        if (!"asc".equalsIgnoreCase(sortDirection) && !"desc".equalsIgnoreCase(sortDirection)) {
            sortDirection = "desc";
        }

        PageResponse<AdminUserResponse> result = adminUserService.getAdminUsers(
                keyword, status, roleName, page, size, sortBy, sortDirection);

        return ResponseEntity.ok(ApiResponse.<PageResponse<AdminUserResponse>>builder()
                .message("Get admin users successfully")
                .data(result)
                .build());
    }

    @GetMapping("/{userId}")
    @Operation(summary = "Get admin user detail")
    public ResponseEntity<ApiResponse<AdminUserResponse>> getAdminUserById(@PathVariable Long userId) {
        AdminUserResponse result = adminUserService.getAdminUserById(userId);
        return ResponseEntity.ok(ApiResponse.<AdminUserResponse>builder()
                .message("Get admin user successfully")
                .data(result)
                .build());
    }

    @PatchMapping("/{userId}/lock")
    @Operation(summary = "Lock user")
    public ResponseEntity<ApiResponse<AdminUserResponse>> lockUser(@PathVariable Long userId) {
        AdminUserResponse result = adminUserService.lockUser(userId);
        return ResponseEntity.ok(ApiResponse.<AdminUserResponse>builder()
                .message("Lock user successfully")
                .data(result)
                .build());
    }

    @PatchMapping("/{userId}/unlock")
    @Operation(summary = "Unlock user")
    public ResponseEntity<ApiResponse<AdminUserResponse>> unlockUser(@PathVariable Long userId) {
        AdminUserResponse result = adminUserService.unlockUser(userId);
        return ResponseEntity.ok(ApiResponse.<AdminUserResponse>builder()
                .message("Unlock user successfully")
                .data(result)
                .build());
    }

    @DeleteMapping("/{userId}")
    @Operation(summary = "Delete user")
    public ResponseEntity<ApiResponse<Void>> deleteUser(@PathVariable Long userId) {
        adminUserService.deleteUser(userId);
        return ResponseEntity.ok(ApiResponse.<Void>builder()
                .message("Delete user successfully")
                .build());
    }
}
