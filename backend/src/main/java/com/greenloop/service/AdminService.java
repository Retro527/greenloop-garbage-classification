package com.greenloop.service;

import com.greenloop.common.BizException;
import com.greenloop.domain.*;
import com.greenloop.repository.*;
import com.greenloop.security.LoginUser;
import com.greenloop.web.Dtos;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class AdminService {
    private final UserRepository userRepository;
    private final RecycleOrderRepository orderRepository;
    private final CategoryRepository categoryRepository;
    private final GarbageItemRepository itemRepository;
    private final ProductRepository productRepository;
    private final ClassifyService classifyService;
    private final PointsService pointsService;
    private final NotificationService notificationService;
    private final OrderService orderService;

    public AdminService(UserRepository userRepository, RecycleOrderRepository orderRepository,
                        CategoryRepository categoryRepository, GarbageItemRepository itemRepository,
                        ProductRepository productRepository, ClassifyService classifyService,
                        PointsService pointsService, NotificationService notificationService,
                        OrderService orderService) {
        this.userRepository = userRepository;
        this.orderRepository = orderRepository;
        this.categoryRepository = categoryRepository;
        this.itemRepository = itemRepository;
        this.productRepository = productRepository;
        this.classifyService = classifyService;
        this.pointsService = pointsService;
        this.notificationService = notificationService;
        this.orderService = orderService;
    }

    public Dtos.StatsOverview overview() {
        List<RecycleOrder> all = orderRepository.findAll();
        LocalDate today = LocalDate.now();
        long todayOrders = all.stream().filter(o -> o.getCreatedAt().toLocalDate().equals(today)).count();
        long pending = all.stream().filter(o -> DomainConstants.OrderStatus.PENDING.equals(o.getStatus())).count();
        long completed = all.stream().filter(o -> DomainConstants.OrderStatus.COMPLETED.equals(o.getStatus())).count();
        double weight = all.stream().filter(o -> DomainConstants.OrderStatus.COMPLETED.equals(o.getStatus()))
                .map(RecycleOrder::getActualWeight).filter(Objects::nonNull)
                .mapToDouble(BigDecimal::doubleValue).sum();
        long users = userRepository.findAll().stream().filter(u -> DomainConstants.Role.USER.equals(u.getRole())).count();
        long recyclers = userRepository.findAll().stream().filter(u -> DomainConstants.Role.RECYCLER.equals(u.getRole())).count();
        return new Dtos.StatsOverview(users, recyclers, all.size(), todayOrders, pending, completed,
                Math.round(weight * 10.0) / 10.0, pointsService.totalPoints(), notificationService.onlineUsers());
    }

    public List<Dtos.TrendPoint> trend(int days) {
        int span = Math.max(1, Math.min(days, 30));
        LocalDate start = LocalDate.now().minusDays(span - 1L);
        List<RecycleOrder> orders = orderRepository.findByCreatedAtAfter(start.atStartOfDay());
        Map<LocalDate, List<RecycleOrder>> grouped = new HashMap<>();
        for (RecycleOrder order : orders) {
            grouped.computeIfAbsent(order.getCreatedAt().toLocalDate(), k -> new ArrayList<>()).add(order);
        }
        List<Dtos.TrendPoint> result = new ArrayList<>();
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("MM-dd");
        for (int i = 0; i < span; i++) {
            LocalDate date = start.plusDays(i);
            List<RecycleOrder> list = grouped.getOrDefault(date, List.of());
            double weight = list.stream().filter(o -> DomainConstants.OrderStatus.COMPLETED.equals(o.getStatus()))
                    .map(RecycleOrder::getActualWeight).filter(Objects::nonNull)
                    .mapToDouble(BigDecimal::doubleValue).sum();
            result.add(new Dtos.TrendPoint(date.format(fmt), list.size(), Math.round(weight * 10.0) / 10.0));
        }
        return result;
    }

    public List<Dtos.AdminUserView> users() {
        return userRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(u -> new Dtos.AdminUserView(u.getId(), u.getUsername(), u.getNickname(), u.getPhone(),
                        u.getRole(), u.getStatus(), u.getCreatedAt())).toList();
    }

    @Transactional
    public void updateUserStatus(Long id, Integer status) {
        User user = userRepository.findById(id).orElseThrow(() -> BizException.notFound("用户不存在"));
        if (DomainConstants.Role.ADMIN.equals(user.getRole())) {
            throw BizException.badRequest("不能禁用管理员账号");
        }
        user.setStatus(status);
        userRepository.save(user);
    }

    public List<Dtos.OrderView> orders(String status) {
        List<RecycleOrder> list = status == null || status.isBlank()
                ? orderRepository.findAllByOrderByCreatedAtDesc()
                : orderRepository.findByStatusOrderByCreatedAtDesc(status);
        return list.stream().map(o -> orderService.toView(o, false)).toList();
    }

    public List<Dtos.CategoryView> categories() {
        return classifyService.allCategories();
    }

    public List<Dtos.ItemView> items() {
        return itemRepository.findAllByOrderByCategoryIdAscIdAsc().stream()
                .map(classifyService::toItemView).toList();
    }

    @Transactional
    public Dtos.CategoryView createCategory(Dtos.CategoryRequest request) {
        if (categoryRepository.findByCode(request.code()).isPresent()) {
            throw BizException.conflict(40903, "分类编码已存在");
        }
        Category c = new Category();
        c.setCode(request.code());
        c.setName(request.name());
        c.setColor(request.color());
        c.setPointsPerKg(request.pointsPerKg());
        c.setDescription(request.description());
        c.setSort(request.sort() == null ? 99 : request.sort());
        c.setStatus(1);
        return classifyService.toCategoryView(categoryRepository.save(c));
    }

    @Transactional
    public Dtos.CategoryView updateCategory(Long id, Dtos.CategoryRequest request) {
        Category c = categoryRepository.findById(id).orElseThrow(() -> BizException.notFound("分类不存在"));
        c.setName(request.name());
        c.setColor(request.color());
        c.setPointsPerKg(request.pointsPerKg());
        c.setDescription(request.description());
        if (request.sort() != null) {
            c.setSort(request.sort());
        }
        return classifyService.toCategoryView(categoryRepository.save(c));
    }

    @Transactional
    public void deleteCategory(Long id) {
        if (itemRepository.countByCategoryIdAndStatus(id, 1) > 0) {
            throw BizException.badRequest("该分类下还有条目，不能删除");
        }
        Category c = categoryRepository.findById(id).orElseThrow(() -> BizException.notFound("分类不存在"));
        c.setStatus(0);
        categoryRepository.save(c);
    }

    @Transactional
    public Dtos.ItemView createItem(Dtos.ItemRequest request) {
        Category category = categoryRepository.findById(request.categoryId())
                .orElseThrow(() -> BizException.badRequest("分类不存在"));
        GarbageItem item = new GarbageItem();
        item.setCategoryId(category.getId());
        item.setName(request.name().trim());
        item.setAlias(request.alias());
        item.setTips(request.tips());
        item.setStatus(request.status() == null ? 1 : request.status());
        item.setSearchCount(0);
        return classifyService.toItemView(itemRepository.save(item));
    }

    @Transactional
    public Dtos.ItemView updateItem(Long id, Dtos.ItemRequest request) {
        GarbageItem item = itemRepository.findById(id).orElseThrow(() -> BizException.notFound("条目不存在"));
        if (categoryRepository.findById(request.categoryId()).isEmpty()) {
            throw BizException.badRequest("分类不存在");
        }
        item.setCategoryId(request.categoryId());
        item.setName(request.name().trim());
        item.setAlias(request.alias());
        item.setTips(request.tips());
        if (request.status() != null) {
            item.setStatus(request.status());
        }
        return classifyService.toItemView(itemRepository.save(item));
    }

    @Transactional
    public void deleteItem(Long id) {
        GarbageItem item = itemRepository.findById(id).orElseThrow(() -> BizException.notFound("条目不存在"));
        item.setStatus(0);
        itemRepository.save(item);
    }

    public List<Dtos.ProductView> products() {
        return productRepository.findAllByOrderBySortAsc().stream().map(this::toProductView).toList();
    }

    @Transactional
    public Dtos.ProductView createProduct(Dtos.ProductRequest request) {
        Product p = new Product();
        applyProduct(p, request);
        return toProductView(productRepository.save(p));
    }

    @Transactional
    public Dtos.ProductView updateProduct(Long id, Dtos.ProductRequest request) {
        Product p = productRepository.findById(id).orElseThrow(() -> BizException.notFound("商品不存在"));
        applyProduct(p, request);
        return toProductView(productRepository.save(p));
    }

    private void applyProduct(Product p, Dtos.ProductRequest request) {
        p.setName(request.name());
        p.setDescription(request.description());
        p.setPointsPrice(request.pointsPrice());
        p.setStock(request.stock());
        p.setStatus(request.status() == null ? 1 : request.status());
        p.setImageUrl(request.imageUrl());
        p.setSort(request.sort() == null ? 99 : request.sort());
    }

    @Transactional
    public Dtos.OrderView adminCancel(LoginUser admin, Long orderId, String reason) {
        return orderService.cancel(admin, orderId, reason == null ? "管理员取消" : reason);
    }

    private Dtos.ProductView toProductView(Product p) {
        return new Dtos.ProductView(p.getId(), p.getName(), p.getDescription(), p.getPointsPrice(),
                p.getStock(), p.getStatus(), p.getImageUrl(), p.getSort());
    }
}
