package com.greenloop.web;

import com.greenloop.common.ApiResponse;
import com.greenloop.security.LoginUser;
import com.greenloop.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class OrderController {
    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping("/orders")
    @PreAuthorize("hasRole('USER')")
    public ApiResponse<Dtos.OrderView> create(@AuthenticationPrincipal LoginUser user,
                                              @Valid @RequestBody Dtos.CreateOrderRequest request) {
        return ApiResponse.ok(orderService.create(user, request));
    }

    @GetMapping("/orders")
    public ApiResponse<List<Dtos.OrderView>> list(@AuthenticationPrincipal LoginUser user,
                                                  @RequestParam(required = false) String status) {
        return ApiResponse.ok(orderService.list(user, status));
    }

    @GetMapping("/orders/{id}")
    public ApiResponse<Dtos.OrderView> detail(@AuthenticationPrincipal LoginUser user, @PathVariable Long id) {
        return ApiResponse.ok(orderService.detail(user, id));
    }

    @GetMapping("/orders/{id}/logs")
    public ApiResponse<List<Dtos.StatusLogView>> logs(@AuthenticationPrincipal LoginUser user, @PathVariable Long id) {
        return ApiResponse.ok(orderService.logs(user, id));
    }

    @PostMapping("/orders/{id}/cancel")
    public ApiResponse<Dtos.OrderView> cancel(@AuthenticationPrincipal LoginUser user,
                                              @PathVariable Long id,
                                              @RequestBody(required = false) Dtos.CancelRequest request) {
        return ApiResponse.ok(orderService.cancel(user, id, request == null ? null : request.reason()));
    }

    @PostMapping("/orders/{id}/accept")
    @PreAuthorize("hasRole('RECYCLER')")
    public ApiResponse<Dtos.OrderView> accept(@AuthenticationPrincipal LoginUser user, @PathVariable Long id) {
        return ApiResponse.ok(orderService.accept(user, id));
    }

    @PostMapping("/orders/{id}/arrive")
    @PreAuthorize("hasRole('RECYCLER')")
    public ApiResponse<Dtos.OrderView> arrive(@AuthenticationPrincipal LoginUser user, @PathVariable Long id) {
        return ApiResponse.ok(orderService.arrive(user, id));
    }

    @PostMapping("/orders/{id}/complete")
    @PreAuthorize("hasRole('RECYCLER')")
    public ApiResponse<Dtos.OrderView> complete(@AuthenticationPrincipal LoginUser user,
                                                @PathVariable Long id,
                                                @Valid @RequestBody Dtos.CompleteOrderRequest request) {
        return ApiResponse.ok(orderService.complete(user, id, request));
    }

    @GetMapping("/recycler/pending")
    @PreAuthorize("hasRole('RECYCLER')")
    public ApiResponse<List<Dtos.OrderView>> pending() {
        return ApiResponse.ok(orderService.pendingForRecycler());
    }

    @GetMapping("/recycler/stats")
    @PreAuthorize("hasRole('RECYCLER')")
    public ApiResponse<Dtos.RecyclerStats> stats(@AuthenticationPrincipal LoginUser user) {
        return ApiResponse.ok(orderService.recyclerStats(user.id()));
    }
}
