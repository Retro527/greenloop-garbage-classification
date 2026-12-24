package com.greenloop.web;

import com.greenloop.common.ApiResponse;
import com.greenloop.security.LoginUser;
import com.greenloop.service.MallService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/mall")
public class MallController {
    private final MallService mallService;

    public MallController(MallService mallService) {
        this.mallService = mallService;
    }

    @GetMapping("/products")
    public ApiResponse<List<Dtos.ProductView>> products() {
        return ApiResponse.ok(mallService.products());
    }

    @PostMapping("/orders")
    @PreAuthorize("hasRole('USER')")
    public ApiResponse<Dtos.MallOrderView> redeem(@AuthenticationPrincipal LoginUser user,
                                                  @Valid @RequestBody Dtos.RedeemRequest request) {
        return ApiResponse.ok(mallService.redeem(user, request));
    }

    @GetMapping("/orders")
    @PreAuthorize("hasRole('USER')")
    public ApiResponse<List<Dtos.MallOrderView>> orders(@AuthenticationPrincipal LoginUser user) {
        return ApiResponse.ok(mallService.myOrders(user.id()));
    }
}
