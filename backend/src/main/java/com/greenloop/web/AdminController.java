package com.greenloop.web;

import com.greenloop.common.ApiResponse;
import com.greenloop.security.LoginUser;
import com.greenloop.service.AdminService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {
    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/stats/overview")
    public ApiResponse<Dtos.StatsOverview> overview() {
        return ApiResponse.ok(adminService.overview());
    }

    @GetMapping("/stats/trend")
    public ApiResponse<List<Dtos.TrendPoint>> trend(@RequestParam(defaultValue = "7") int days) {
        return ApiResponse.ok(adminService.trend(days));
    }

    @GetMapping("/users")
    public ApiResponse<List<Dtos.AdminUserView>> users() {
        return ApiResponse.ok(adminService.users());
    }

    @PutMapping("/users/{id}/status")
    public ApiResponse<Void> updateUserStatus(@PathVariable Long id, @Valid @RequestBody Dtos.StatusRequest request) {
        adminService.updateUserStatus(id, request.status());
        return ApiResponse.ok();
    }

    @GetMapping("/orders")
    public ApiResponse<List<Dtos.OrderView>> orders(@RequestParam(required = false) String status) {
        return ApiResponse.ok(adminService.orders(status));
    }

    @PostMapping("/orders/{id}/cancel")
    public ApiResponse<Dtos.OrderView> cancelOrder(@AuthenticationPrincipal LoginUser admin,
                                                   @PathVariable Long id,
                                                   @RequestBody(required = false) Dtos.CancelRequest request) {
        return ApiResponse.ok(adminService.adminCancel(admin, id, request == null ? null : request.reason()));
    }

    @GetMapping("/categories")
    public ApiResponse<List<Dtos.CategoryView>> categories() {
        return ApiResponse.ok(adminService.categories());
    }

    @PostMapping("/categories")
    public ApiResponse<Dtos.CategoryView> createCategory(@Valid @RequestBody Dtos.CategoryRequest request) {
        return ApiResponse.ok(adminService.createCategory(request));
    }

    @PutMapping("/categories/{id}")
    public ApiResponse<Dtos.CategoryView> updateCategory(@PathVariable Long id,
                                                         @Valid @RequestBody Dtos.CategoryRequest request) {
        return ApiResponse.ok(adminService.updateCategory(id, request));
    }

    @DeleteMapping("/categories/{id}")
    public ApiResponse<Void> deleteCategory(@PathVariable Long id) {
        adminService.deleteCategory(id);
        return ApiResponse.ok();
    }

    @GetMapping("/items")
    public ApiResponse<List<Dtos.ItemView>> items() {
        return ApiResponse.ok(adminService.items());
    }

    @PostMapping("/items")
    public ApiResponse<Dtos.ItemView> createItem(@Valid @RequestBody Dtos.ItemRequest request) {
        return ApiResponse.ok(adminService.createItem(request));
    }

    @PutMapping("/items/{id}")
    public ApiResponse<Dtos.ItemView> updateItem(@PathVariable Long id,
                                                 @Valid @RequestBody Dtos.ItemRequest request) {
        return ApiResponse.ok(adminService.updateItem(id, request));
    }

    @DeleteMapping("/items/{id}")
    public ApiResponse<Void> deleteItem(@PathVariable Long id) {
        adminService.deleteItem(id);
        return ApiResponse.ok();
    }

    @GetMapping("/products")
    public ApiResponse<List<Dtos.ProductView>> products() {
        return ApiResponse.ok(adminService.products());
    }

    @PostMapping("/products")
    public ApiResponse<Dtos.ProductView> createProduct(@Valid @RequestBody Dtos.ProductRequest request) {
        return ApiResponse.ok(adminService.createProduct(request));
    }

    @PutMapping("/products/{id}")
    public ApiResponse<Dtos.ProductView> updateProduct(@PathVariable Long id,
                                                       @Valid @RequestBody Dtos.ProductRequest request) {
        return ApiResponse.ok(adminService.updateProduct(id, request));
    }
}
