package com.greenloop.service;

import com.greenloop.common.BizException;
import com.greenloop.domain.*;
import com.greenloop.repository.*;
import com.greenloop.security.LoginUser;
import com.greenloop.web.Dtos;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;

@Service
public class OrderService {
    private static final BigDecimal MIN_ITEM_WEIGHT = new BigDecimal("0.01");
    private static final BigDecimal MAX_ITEM_WEIGHT = new BigDecimal("50");
    private static final Map<String, LocalTime> TIME_SLOTS = Map.of(
            "09:00-12:00", LocalTime.of(9, 0),
            "14:00-18:00", LocalTime.of(14, 0),
            "19:00-21:00", LocalTime.of(19, 0));

    private final RecycleOrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final OrderStatusLogRepository logRepository;
    private final UserRepository userRepository;
    private final GarbageItemRepository itemRepository;
    private final CategoryRepository categoryRepository;
    private final UserService userService;
    private final MessageService messageService;
    private final PointsService pointsService;

    public OrderService(RecycleOrderRepository orderRepository, OrderItemRepository orderItemRepository,
                        OrderStatusLogRepository logRepository, UserRepository userRepository,
                        GarbageItemRepository itemRepository, CategoryRepository categoryRepository,
                        UserService userService, MessageService messageService, PointsService pointsService) {
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.logRepository = logRepository;
        this.userRepository = userRepository;
        this.itemRepository = itemRepository;
        this.categoryRepository = categoryRepository;
        this.userService = userService;
        this.messageService = messageService;
        this.pointsService = pointsService;
    }

    @Transactional
    public Dtos.OrderView create(LoginUser loginUser, Dtos.CreateOrderRequest request) {
        if (!DomainConstants.Role.USER.equals(loginUser.role())) {
            throw BizException.forbidden("只有居民可以创建回收预约");
        }
        Address address = userService.requireOwnedAddress(loginUser.id(), request.addressId());
        validateAppointment(request.appointmentDate(), request.timeSlot(), LocalDateTime.now());
        if (request.items() == null || request.items().isEmpty()) {
            throw BizException.badRequest("请至少选择一个回收品类");
        }

        Map<Long, GarbageItem> items = new HashMap<>();
        BigDecimal total = BigDecimal.ZERO;
        for (Dtos.OrderItemRequest itemReq : request.items()) {
            GarbageItem item = itemRepository.findById(itemReq.itemId())
                    .filter(i -> i.getStatus() != null && i.getStatus() == 1)
                    .orElseThrow(() -> BizException.badRequest("回收品类不存在或已下架"));
            items.put(item.getId(), item);
            total = total.add(itemReq.estimatedWeight());
        }
        if (total.compareTo(new BigDecimal("0.5")) < 0 || total.compareTo(new BigDecimal("50")) > 0) {
            throw BizException.badRequest("单笔预估重量需在 0.5–50kg 之间");
        }

        RecycleOrder order = new RecycleOrder();
        order.setOrderNo("R" + System.currentTimeMillis());
        order.setUserId(loginUser.id());
        order.setContactName(address.getContactName());
        order.setContactPhone(address.getPhone());
        order.setAddressDetail(address.getDetail());
        order.setRegionCode("310000");
        order.setAppointmentDate(request.appointmentDate());
        order.setTimeSlot(request.timeSlot());
        order.setStatus(DomainConstants.OrderStatus.PENDING);
        order.setEstimatedWeight(total);
        order.setPointsAwarded(0);
        order.setRemark(request.remark());
        RecycleOrder saved = orderRepository.save(order);

        for (Dtos.OrderItemRequest itemReq : request.items()) {
            GarbageItem item = items.get(itemReq.itemId());
            Category category = categoryRepository.findById(item.getCategoryId()).orElse(null);
            OrderItem oi = new OrderItem();
            oi.setOrderId(saved.getId());
            oi.setItemId(item.getId());
            oi.setItemName(item.getName());
            oi.setCategoryName(category == null ? "未分类" : category.getName());
            oi.setEstimatedWeight(itemReq.estimatedWeight());
            oi.setPointsPerKg(category == null ? BigDecimal.ZERO : category.getPointsPerKg());
            orderItemRepository.save(oi);
        }
        addLog(saved.getId(), null, DomainConstants.OrderStatus.PENDING, loginUser, "居民提交回收预约");

        String timeText = request.appointmentDate() + " " + request.timeSlot();
        for (User recycler : userRepository.findByRoleAndStatus(DomainConstants.Role.RECYCLER, 1)) {
            messageService.send(recycler.getId(), "ORDER", "收到新的回收预约",
                    "订单 " + saved.getOrderNo() + "，预约 " + timeText + "，预估 " + total.stripTrailingZeros().toPlainString()
                            + "kg，请及时接单。", "ORDER", saved.getId());
        }
        return toView(saved, true);
    }

    static void validateAppointment(LocalDate appointmentDate, String timeSlot, LocalDateTime now) {
        LocalDate today = now.toLocalDate();
        if (appointmentDate.isBefore(today)) {
            throw BizException.badRequest("预约日期不能早于今天");
        }
        if (appointmentDate.isAfter(today.plusDays(7))) {
            throw BizException.badRequest("最多只能预约未来 7 天");
        }
        LocalTime slotStart = TIME_SLOTS.get(timeSlot);
        if (slotStart == null) {
            throw BizException.badRequest("预约时段不合法");
        }
        if (LocalDateTime.of(appointmentDate, slotStart).isBefore(now.plusHours(2))) {
            throw BizException.badRequest("预约时段需至少提前 2 小时");
        }
    }

    public List<Dtos.OrderView> list(LoginUser user, String status) {
        List<RecycleOrder> orders;
        if (DomainConstants.Role.ADMIN.equals(user.role())) {
            orders = orderRepository.findAllByOrderByCreatedAtDesc();
        } else if (DomainConstants.Role.RECYCLER.equals(user.role())) {
            if (DomainConstants.OrderStatus.PENDING.equals(status)) {
                orders = orderRepository.findByStatusOrderByCreatedAtDesc(status);
            } else {
                orders = status == null || status.isBlank()
                        ? orderRepository.findByRecyclerIdOrderByCreatedAtDesc(user.id())
                        : orderRepository.findByRecyclerIdAndStatusOrderByCreatedAtDesc(user.id(), status);
            }
        } else {
            orders = status == null || status.isBlank()
                    ? orderRepository.findByUserIdOrderByCreatedAtDesc(user.id())
                    : orderRepository.findByUserIdAndStatusOrderByCreatedAtDesc(user.id(), status);
        }
        return orders.stream().map(o -> toView(o, false)).toList();
    }

    public Dtos.OrderView detail(LoginUser user, Long id) {
        RecycleOrder order = requireOrder(id);
        assertCanView(user, order);
        return toView(order, true);
    }

    public List<Dtos.StatusLogView> logs(LoginUser user, Long id) {
        RecycleOrder order = requireOrder(id);
        assertCanView(user, order);
        return logRepository.findByOrderIdOrderByCreatedAtAsc(id).stream()
                .map(l -> new Dtos.StatusLogView(l.getId(), l.getFromStatus(), l.getToStatus(),
                        l.getOperatorRole(), l.getRemark(), l.getCreatedAt()))
                .toList();
    }

    @Transactional
    public Dtos.OrderView cancel(LoginUser user, Long id, String reason) {
        RecycleOrder order = requireOrder(id);
        boolean isOwner = DomainConstants.Role.USER.equals(user.role()) && order.getUserId().equals(user.id());
        boolean isAdmin = DomainConstants.Role.ADMIN.equals(user.role());
        if (!isOwner && !isAdmin) {
            throw BizException.forbidden("无权取消该订单");
        }
        if (!DomainConstants.OrderStatus.PENDING.equals(order.getStatus())
                && !DomainConstants.OrderStatus.ACCEPTED.equals(order.getStatus())
                && !(isAdmin && DomainConstants.OrderStatus.IN_PROGRESS.equals(order.getStatus()))) {
            throw BizException.conflict(40901, "当前状态不可取消");
        }
        String from = order.getStatus();
        order.setStatus(DomainConstants.OrderStatus.CANCELLED);
        order.setCancelReason(reason == null || reason.isBlank() ? "用户取消" : reason);
        order.setCancelledAt(LocalDateTime.now());
        orderRepository.save(order);
        addLog(order.getId(), from, order.getStatus(), user, order.getCancelReason());
        if (order.getRecyclerId() != null) {
            messageService.send(order.getRecyclerId(), "ORDER", "订单已取消",
                    "订单 " + order.getOrderNo() + " 已被取消：" + order.getCancelReason(), "ORDER", order.getId());
        }
        if (isAdmin) {
            messageService.send(order.getUserId(), "ORDER", "订单已取消",
                    "管理员取消了订单 " + order.getOrderNo() + "，原因：" + order.getCancelReason(), "ORDER", order.getId());
        }
        return toView(order, true);
    }

    @Transactional
    public Dtos.OrderView accept(LoginUser recycler, Long id) {
        if (!DomainConstants.Role.RECYCLER.equals(recycler.role())) {
            throw BizException.forbidden("只有回收员可以接单");
        }
        int updated = orderRepository.accept(id, recycler.id(), LocalDateTime.now());
        if (updated == 0) {
            throw BizException.conflict(40901, "订单已被其他回收员接单，请刷新列表");
        }
        RecycleOrder order = requireOrder(id);
        addLog(order.getId(), DomainConstants.OrderStatus.PENDING, DomainConstants.OrderStatus.ACCEPTED,
                recycler, "回收员接单");
        messageService.send(order.getUserId(), "ORDER", "订单已被接单",
                "回收员 " + recycler.nickname() + " 已接单，订单 " + order.getOrderNo()
                        + "，预约 " + order.getAppointmentDate() + " " + order.getTimeSlot() + "。", "ORDER", order.getId());
        return toView(order, true);
    }

    @Transactional
    public Dtos.OrderView arrive(LoginUser recycler, Long id) {
        RecycleOrder order = requireOrder(id);
        if (!DomainConstants.Role.RECYCLER.equals(recycler.role()) || !Objects.equals(order.getRecyclerId(), recycler.id())) {
            throw BizException.forbidden("只能操作自己接的订单");
        }
        if (!DomainConstants.OrderStatus.ACCEPTED.equals(order.getStatus())) {
            throw BizException.conflict(40901, "当前状态不能开始服务");
        }
        String from = order.getStatus();
        order.setStatus(DomainConstants.OrderStatus.IN_PROGRESS);
        order.setStartedAt(LocalDateTime.now());
        orderRepository.save(order);
        addLog(order.getId(), from, order.getStatus(), recycler, "回收员到达现场，开始称重");
        messageService.send(order.getUserId(), "ORDER", "回收员已到达",
                "回收员 " + recycler.nickname() + " 已到达，正在称重。", "ORDER", order.getId());
        return toView(order, true);
    }

    @Transactional
    public Dtos.OrderView complete(LoginUser recycler, Long id, Dtos.CompleteOrderRequest request) {
        RecycleOrder order = requireOrder(id);
        if (!DomainConstants.Role.RECYCLER.equals(recycler.role()) || !Objects.equals(order.getRecyclerId(), recycler.id())) {
            throw BizException.forbidden("只能操作自己接的订单");
        }
        if (!DomainConstants.OrderStatus.IN_PROGRESS.equals(order.getStatus())) {
            throw BizException.conflict(40901, "当前状态不能完成订单");
        }
        if (request == null || request.items() == null || request.items().isEmpty()) {
            throw BizException.badRequest("请填写实际重量");
        }
        List<OrderItem> orderItems = orderItemRepository.findByOrderIdOrderByIdAsc(id);
        Map<Long, BigDecimal> weights = new HashMap<>();
        for (Dtos.CompleteItem item : request.items()) {
            if (item == null || item.orderItemId() == null || item.actualWeight() == null) {
                throw BizException.badRequest("称重明细不完整");
            }
            if (weights.put(item.orderItemId(), item.actualWeight()) != null) {
                throw BizException.badRequest("称重明细包含重复品类");
            }
            if (item.actualWeight().compareTo(MIN_ITEM_WEIGHT) < 0 || item.actualWeight().compareTo(MAX_ITEM_WEIGHT) > 0) {
                throw BizException.badRequest("单品实际重量需在 0.01–50kg 之间");
            }
        }
        BigDecimal total = BigDecimal.ZERO;
        int points = 0;
        Map<Long, BigDecimal> updatedWeights = new LinkedHashMap<>();
        for (OrderItem oi : orderItems) {
            BigDecimal weight = weights.get(oi.getId());
            if (weight == null) {
                throw BizException.badRequest("请填写所有品类的实际重量");
            }
            updatedWeights.put(oi.getId(), weight);
            total = total.add(weight);
            points += weight.multiply(oi.getPointsPerKg()).setScale(0, RoundingMode.DOWN).intValue();
        }
        if (updatedWeights.size() != weights.size()) {
            throw BizException.badRequest("称重明细包含不属于该订单的品类");
        }
        if (points > 5000) {
            points = 5000;
        }
        LocalDateTime completedAt = LocalDateTime.now();
        int updated = orderRepository.complete(id, recycler.id(), total, points, completedAt);
        if (updated == 0) {
            throw BizException.conflict(40901, "订单状态已变化，不能重复完成");
        }
        for (OrderItem oi : orderItems) {
            oi.setActualWeight(updatedWeights.get(oi.getId()));
        }
        orderItemRepository.saveAll(orderItems);
        RecycleOrder completed = requireOrder(id);
        String from = DomainConstants.OrderStatus.IN_PROGRESS;
        addLog(completed.getId(), from, completed.getStatus(), recycler,
                "完成回收，实际重量 " + total.stripTrailingZeros().toPlainString() + "kg");
        pointsService.award(completed.getUserId(), points, "ORDER:" + completed.getId(), completed.getId(), "回收订单完成奖励");
        messageService.send(completed.getUserId(), "ORDER", "订单已完成，积分到账",
                "本单回收 " + total.stripTrailingZeros().toPlainString() + "kg，获得 " + points + " 积分。",
                "ORDER", completed.getId());
        return toView(completed, true);
    }

    public List<Dtos.OrderView> pendingForRecycler() {
        return orderRepository.findByStatusOrderByCreatedAtDesc(DomainConstants.OrderStatus.PENDING).stream()
                .map(o -> toView(o, false)).toList();
    }

    public Dtos.RecyclerStats recyclerStats(Long recyclerId) {
        List<RecycleOrder> orders = orderRepository.findByRecyclerIdOrderByCreatedAtDesc(recyclerId);
        long completed = orders.stream().filter(o -> DomainConstants.OrderStatus.COMPLETED.equals(o.getStatus())).count();
        double weight = orders.stream().filter(o -> DomainConstants.OrderStatus.COMPLETED.equals(o.getStatus()))
                .map(RecycleOrder::getActualWeight).filter(Objects::nonNull)
                .mapToDouble(BigDecimal::doubleValue).sum();
        long inProgress = orders.stream().filter(o -> DomainConstants.OrderStatus.IN_PROGRESS.equals(o.getStatus())).count();
        return new Dtos.RecyclerStats(completed, Math.round(weight * 10.0) / 10.0, inProgress);
    }

    public RecycleOrder requireOrder(Long id) {
        return orderRepository.findById(id).orElseThrow(() -> BizException.notFound("订单不存在"));
    }

    private void assertCanView(LoginUser user, RecycleOrder order) {
        if (DomainConstants.Role.ADMIN.equals(user.role())) {
            return;
        }
        if (DomainConstants.Role.USER.equals(user.role()) && order.getUserId().equals(user.id())) {
            return;
        }
        if (DomainConstants.Role.RECYCLER.equals(user.role())
                && (Objects.equals(order.getRecyclerId(), user.id())
                || DomainConstants.OrderStatus.PENDING.equals(order.getStatus()))) {
            return;
        }
        throw BizException.notFound("订单不存在");
    }

    private void addLog(Long orderId, String from, String to, LoginUser operator, String remark) {
        OrderStatusLog log = new OrderStatusLog();
        log.setOrderId(orderId);
        log.setFromStatus(from);
        log.setToStatus(to);
        log.setOperatorId(operator.id());
        log.setOperatorRole(operator.role());
        log.setRemark(remark);
        logRepository.save(log);
    }

    public Dtos.OrderView toView(RecycleOrder order, boolean withDetail) {
        String userName = userRepository.findById(order.getUserId()).map(User::getNickname).orElse("居民");
        String recyclerName = order.getRecyclerId() == null ? null
                : userRepository.findById(order.getRecyclerId()).map(User::getNickname).orElse("回收员");
        List<Dtos.OrderItemView> items = withDetail
                ? orderItemRepository.findByOrderIdOrderByIdAsc(order.getId()).stream()
                .map(i -> new Dtos.OrderItemView(i.getId(), i.getItemId(), i.getItemName(), i.getCategoryName(),
                        i.getEstimatedWeight(), i.getActualWeight(), i.getPointsPerKg())).toList()
                : List.of();
        List<Dtos.StatusLogView> logs = withDetail
                ? logRepository.findByOrderIdOrderByCreatedAtAsc(order.getId()).stream()
                .map(l -> new Dtos.StatusLogView(l.getId(), l.getFromStatus(), l.getToStatus(),
                        l.getOperatorRole(), l.getRemark(), l.getCreatedAt())).toList()
                : List.of();
        return new Dtos.OrderView(order.getId(), order.getOrderNo(), order.getUserId(), userName,
                order.getRecyclerId(), recyclerName, order.getContactName(), order.getContactPhone(),
                order.getAddressDetail(), order.getAppointmentDate(), order.getTimeSlot(), order.getStatus(),
                order.getEstimatedWeight(), order.getActualWeight(), order.getPointsAwarded(),
                order.getRemark(), order.getCancelReason(), order.getAcceptedAt(), order.getStartedAt(),
                order.getCompletedAt(), order.getCreatedAt(), items, logs);
    }
}
