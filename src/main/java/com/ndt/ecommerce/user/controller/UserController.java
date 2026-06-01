package com.ndt.ecommerce.user.controller;

import com.ndt.ecommerce.common.response.ApiResponse;
import com.ndt.ecommerce.user.dto.request.UpdateUserProfileRequest;
import com.ndt.ecommerce.user.dto.response.UserProfileResponse;
import com.ndt.ecommerce.user.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
@Tag(name = "User Profile", description = "User profile management APIs")
@SecurityRequirement(name = "bearerAuth")
public class UserController {

    private final UserService userService;

    @GetMapping("/me")
    @Operation(summary = "Get current user profile")
    public ApiResponse<UserProfileResponse> getMyProfile() {
        UserProfileResponse response = userService.getMyProfile();
        return ApiResponse.success("Get user profile successfully", response);
    }

    @PutMapping("/me")
    @Operation(summary = "Update current user profile")
    public ApiResponse<UserProfileResponse> updateMyProfile(
            @Valid @RequestBody UpdateUserProfileRequest request) {
        UserProfileResponse response = userService.updateMyProfile(request);
        return ApiResponse.success("Update user profile successfully", response);
    }
}
