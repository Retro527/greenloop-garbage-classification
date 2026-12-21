package com.greenloop.web;

import com.greenloop.common.ApiResponse;
import com.greenloop.security.LoginUser;
import com.greenloop.service.UserService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class UserController {
    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/users/me")
    public ApiResponse<Dtos.UserView> me(@AuthenticationPrincipal LoginUser user) {
        return ApiResponse.ok(userService.me(user.id()));
    }

    @PutMapping("/users/me")
    public ApiResponse<Dtos.UserView> update(@AuthenticationPrincipal LoginUser user,
                                             @Valid @RequestBody Dtos.ProfileRequest request) {
        return ApiResponse.ok(userService.updateProfile(user.id(), request));
    }

    @GetMapping("/addresses")
    public ApiResponse<List<Dtos.AddressView>> addresses(@AuthenticationPrincipal LoginUser user) {
        return ApiResponse.ok(userService.addresses(user.id()));
    }

    @PostMapping("/addresses")
    public ApiResponse<Dtos.AddressView> createAddress(@AuthenticationPrincipal LoginUser user,
                                                       @Valid @RequestBody Dtos.AddressRequest request) {
        return ApiResponse.ok(userService.createAddress(user.id(), request));
    }

    @PutMapping("/addresses/{id}")
    public ApiResponse<Dtos.AddressView> updateAddress(@AuthenticationPrincipal LoginUser user,
                                                       @PathVariable Long id,
                                                       @Valid @RequestBody Dtos.AddressRequest request) {
        return ApiResponse.ok(userService.updateAddress(user.id(), id, request));
    }

    @DeleteMapping("/addresses/{id}")
    public ApiResponse<Void> deleteAddress(@AuthenticationPrincipal LoginUser user, @PathVariable Long id) {
        userService.deleteAddress(user.id(), id);
        return ApiResponse.ok();
    }
}
