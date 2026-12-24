package com.greenloop.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class Dtos {
    private Dtos() {}

    public record LoginRequest(@NotBlank String username, @NotBlank String password) {}

    public record RegisterRequest(
            @NotBlank @Size(min = 3, max = 20) String username,
            @NotBlank @Size(min = 6, max = 32) String password,
            @NotBlank @Size(max = 32) String nickname,
            @Size(max = 20) String phone,
            @Pattern(regexp = "USER|RECYCLER", message = "只能注册居民或回收员") String role) {}

    public record UserView(Long id, String username, String nickname, String phone, String role, String regionCode) {}

    public record AuthView(String token, UserView user) {}

    public record ProfileRequest(@Size(max = 32) String nickname, @Size(max = 20) String phone) {}

    public record AddressRequest(
            @NotBlank @Size(max = 32) String contactName,
            @NotBlank @Size(max = 20) String phone,
            @NotBlank @Size(max = 255) String detail,
            Boolean isDefault) {}

    public record AddressView(Long id, String contactName, String phone, String detail, Boolean isDefault) {}

    public record CategoryView(Long id, String code, String name, String color,
                               BigDecimal pointsPerKg, String description, Integer sort) {}

    public record CategoryRequest(
            @NotBlank String code,
            @NotBlank String name,
            @NotBlank String color,
            @NotNull @DecimalMin("0") BigDecimal pointsPerKg,
            String description,
            Integer sort) {}

    public record ItemView(Long id, Long categoryId, String categoryName, String categoryColor,
                           String name, String alias, String tips, Integer status, Integer searchCount) {}

    public record ItemRequest(
            @NotNull Long categoryId,
            @NotBlank @Size(max = 64) String name,
            @Size(max = 255) String alias,
            @Size(max = 500) String tips,
            Integer status) {}

    public record TextRequest(@NotBlank String text) {}

    public record ClassifyResult(String keyword, List<ItemView> items, String tip) {}

    public record OrderItemRequest(
            @NotNull Long itemId,
            @NotNull @DecimalMin(value = "0.1") @DecimalMax(value = "50") BigDecimal estimatedWeight) {}

    public record CreateOrderRequest(
            @NotNull Long addressId,
            @NotNull LocalDate appointmentDate,
            @NotBlank String timeSlot,
            @Size(max = 255) String remark,
            @NotEmpty List<@Valid @NotNull OrderItemRequest> items) {}

    public record CompleteItem(
            @NotNull Long orderItemId,
            @NotNull @DecimalMin(value = "0.01") @DecimalMax(value = "50") BigDecimal actualWeight) {}

    public record CompleteOrderRequest(@NotEmpty List<@Valid @NotNull CompleteItem> items) {}

    public record CancelRequest(@Size(max = 255) String reason) {}

    public record OrderItemView(Long id, Long itemId, String itemName, String categoryName,
                                BigDecimal estimatedWeight, BigDecimal actualWeight, BigDecimal pointsPerKg) {}

    public record StatusLogView(Long id, String fromStatus, String toStatus, String operatorRole,
                                String remark, LocalDateTime createdAt) {}

    public record OrderView(
            Long id, String orderNo, Long userId, String userName, Long recyclerId, String recyclerName,
            String contactName, String contactPhone, String addressDetail,
            LocalDate appointmentDate, String timeSlot, String status,
            BigDecimal estimatedWeight, BigDecimal actualWeight, Integer pointsAwarded,
            String remark, String cancelReason,
            LocalDateTime acceptedAt, LocalDateTime startedAt, LocalDateTime completedAt,
            LocalDateTime createdAt,
            List<OrderItemView> items, List<StatusLogView> logs) {}

    public record MessageView(Long id, String type, String title, String content,
                              String bizType, Long bizId, Boolean isRead, LocalDateTime createdAt) {}

    public record UnreadView(long count) {}

    public record PointsAccountView(Integer balance, Integer totalEarned, Integer totalSpent) {}

    public record PointsLogView(Long id, Integer changeAmount, String type, Integer balanceAfter,
                                String remark, LocalDateTime createdAt) {}

    public record ProductView(Long id, String name, String description, Integer pointsPrice,
                              Integer stock, Integer status, String imageUrl, Integer sort) {}

    public record ProductRequest(
            @NotBlank @Size(max = 64) String name,
            @Size(max = 500) String description,
            @NotNull @Min(1) Integer pointsPrice,
            @NotNull @Min(0) Integer stock,
            Integer status,
            String imageUrl,
            Integer sort) {}

    public record RedeemRequest(
            @NotNull Long productId,
            @NotNull @Min(1) @Max(10) Integer quantity,
            @NotBlank @Size(max = 32) String receiverName,
            @NotBlank @Size(max = 20) String receiverPhone,
            @NotBlank @Size(max = 255) String addressDetail) {}

    public record MallOrderView(Long id, String orderNo, Long productId, String productName,
                                Integer pointsCost, Integer quantity, String status,
                                String receiverName, String receiverPhone, String addressDetail,
                                LocalDateTime createdAt) {}

    public record AdminUserView(Long id, String username, String nickname, String phone,
                                String role, Integer status, LocalDateTime createdAt) {}

    public record StatusRequest(@NotNull @Min(0) @Max(1) Integer status) {}

    public record StatsOverview(long users, long recyclers, long orders, long todayOrders,
                                long pendingOrders, long completedOrders,
                                double totalWeight, int totalPoints, int onlineUsers) {}

    public record TrendPoint(String date, long orders, double weight) {}

    public record RecyclerStats(long completedOrders, double totalWeight, long inProgressOrders) {}

    public record CountView(long count) {}
}
