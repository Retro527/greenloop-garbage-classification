package com.greenloop.service;

import com.greenloop.common.BizException;
import com.greenloop.domain.GarbageItem;
import com.greenloop.domain.OrderItem;
import com.greenloop.domain.OrderStatusLog;
import com.greenloop.domain.PointsAccount;
import com.greenloop.domain.RecycleOrder;
import com.greenloop.domain.User;
import com.greenloop.repository.GarbageItemRepository;
import com.greenloop.repository.MessageRepository;
import com.greenloop.repository.OrderItemRepository;
import com.greenloop.repository.OrderStatusLogRepository;
import com.greenloop.repository.PointsAccountRepository;
import com.greenloop.repository.PointsLogRepository;
import com.greenloop.repository.RecycleOrderRepository;
import com.greenloop.repository.UserRepository;
import com.greenloop.security.LoginUser;
import com.greenloop.web.Dtos;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:greenloop-completion-it;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.h2.console.enabled=false",
        "logging.level.root=WARN"
})
class OrderCompletionIntegrationTest {
    @Autowired
    private OrderService orderService;
    @Autowired
    private RecycleOrderRepository orderRepository;
    @Autowired
    private OrderItemRepository orderItemRepository;
    @Autowired
    private OrderStatusLogRepository logRepository;
    @Autowired
    private PointsAccountRepository accountRepository;
    @Autowired
    private PointsLogRepository pointsLogRepository;
    @Autowired
    private MessageRepository messageRepository;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private GarbageItemRepository itemRepository;

    @Test
    void onlyOneOfTwoConcurrentCompletionsMaySucceed() throws Exception {
        Fixture fixture = createInProgressOrder("race");
        OrderItem line = fixture.lines().get(0);
        BigDecimal actualWeight = new BigDecimal("2.50");
        int expectedPoints = 20;
        PointsAccount pointsBefore = accountRepository.findById(fixture.resident().getId()).orElseThrow();
        Dtos.CompleteOrderRequest request = new Dtos.CompleteOrderRequest(
                List.of(new Dtos.CompleteItem(line.getId(), actualWeight)));
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        try {
            Callable<Object> task = () -> {
                ready.countDown();
                start.await(10, TimeUnit.SECONDS);
                try {
                    return orderService.complete(fixture.recyclerLogin(), fixture.order().getId(), request);
                } catch (Throwable failure) {
                    return failure;
                }
            };
            Future<Object> first = pool.submit(task);
            Future<Object> second = pool.submit(task);
            assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();
            start.countDown();
            List<Object> results = List.of(first.get(30, TimeUnit.SECONDS), second.get(30, TimeUnit.SECONDS));

            assertThat(results.stream().filter(Dtos.OrderView.class::isInstance)).hasSize(1);
            Object failure = results.stream().filter(result -> !(result instanceof Dtos.OrderView)).findFirst().orElseThrow();
            assertThat(failure).isInstanceOf(BizException.class);
            BizException conflict = (BizException) failure;
            assertThat(conflict.getStatus()).isEqualTo(HttpStatus.CONFLICT);
            assertThat(conflict.getCode()).isEqualTo(40901);
        } finally {
            pool.shutdownNow();
        }

        RecycleOrder completed = orderRepository.findById(fixture.order().getId()).orElseThrow();
        assertThat(completed.getStatus()).isEqualTo("COMPLETED");
        assertThat(completed.getActualWeight()).isEqualByComparingTo(actualWeight);
        assertThat(completed.getPointsAwarded()).isEqualTo(expectedPoints);
        assertThat(completed.getCompletedAt()).isNotNull();
        assertThat(completed.getVersion()).isGreaterThan(fixture.order().getVersion());

        PointsAccount pointsAfter = accountRepository.findById(fixture.resident().getId()).orElseThrow();
        assertThat(pointsAfter.getBalance()).isEqualTo(pointsBefore.getBalance() + expectedPoints);
        assertThat(pointsAfter.getTotalEarned()).isEqualTo(pointsBefore.getTotalEarned() + expectedPoints);
        assertThat(pointsAfter.getTotalSpent()).isEqualTo(pointsBefore.getTotalSpent());
        assertThat(pointsLogRepository.existsByUserIdAndEventKey(fixture.resident().getId(),
                "ORDER:" + fixture.order().getId())).isTrue();

        List<OrderStatusLog> completionLogs = logRepository.findByOrderIdOrderByCreatedAtAsc(fixture.order().getId())
                .stream().filter(log -> "COMPLETED".equals(log.getToStatus())).toList();
        assertThat(completionLogs).hasSize(1);
        assertThat(completionLogs.get(0).getFromStatus()).isEqualTo("IN_PROGRESS");
        long completionMessages = messageRepository.findByUserIdOrderByCreatedAtDesc(fixture.resident().getId())
                .stream().filter(message -> fixture.order().getId().equals(message.getBizId()))
                .filter(message -> "订单已完成，积分到账".equals(message.getTitle())).count();
        assertThat(completionMessages).isEqualTo(1);
    }

    @Test
    void invalidCompletionItemsAreRejectedWithoutChangingTheOrder() {
        Fixture fixture = createInProgressOrder("invalid");
        OrderItem line = fixture.lines().get(0);
        PointsAccount pointsBefore = accountRepository.findById(fixture.resident().getId()).orElseThrow();

        List<Dtos.CompleteOrderRequest> invalidRequests = new ArrayList<>();
        invalidRequests.add(new Dtos.CompleteOrderRequest(List.of(
                new Dtos.CompleteItem(line.getId(), new BigDecimal("-1.00")))));
        invalidRequests.add(new Dtos.CompleteOrderRequest(List.of(
                new Dtos.CompleteItem(line.getId(), new BigDecimal("0.00")))));
        invalidRequests.add(new Dtos.CompleteOrderRequest(List.of(
                new Dtos.CompleteItem(line.getId(), new BigDecimal("50.01")))));
        invalidRequests.add(new Dtos.CompleteOrderRequest(List.of(
                new Dtos.CompleteItem(line.getId(), BigDecimal.ONE), new Dtos.CompleteItem(line.getId(), BigDecimal.ONE))));
        invalidRequests.add(new Dtos.CompleteOrderRequest(List.of(
                new Dtos.CompleteItem(line.getId(), BigDecimal.ONE), new Dtos.CompleteItem(999999L, BigDecimal.ONE))));
        invalidRequests.add(new Dtos.CompleteOrderRequest(List.of()));

        for (Dtos.CompleteOrderRequest request : invalidRequests) {
            assertThatThrownBy(() -> orderService.complete(fixture.recyclerLogin(), fixture.order().getId(), request))
                    .isInstanceOf(BizException.class)
                    .satisfies(error -> assertThat(((BizException) error).getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
        }

        RecycleOrder unchanged = orderRepository.findById(fixture.order().getId()).orElseThrow();
        assertThat(unchanged.getStatus()).isEqualTo("IN_PROGRESS");
        assertThat(unchanged.getActualWeight()).isNull();
        assertThat(unchanged.getPointsAwarded()).isZero();
        assertThat(unchanged.getCompletedAt()).isNull();
        assertThat(logRepository.findByOrderIdOrderByCreatedAtAsc(unchanged.getId())).isEmpty();
        assertThat(accountRepository.findById(fixture.resident().getId()).orElseThrow().getBalance())
                .isEqualTo(pointsBefore.getBalance());
        assertThat(messageRepository.findByUserIdOrderByCreatedAtDesc(fixture.resident().getId()).stream()
                .filter(message -> unchanged.getId().equals(message.getBizId())).count()).isZero();
    }

    private Fixture createInProgressOrder(String tag) {
        User resident = userRepository.findByUsername("user").orElseThrow();
        User recycler = userRepository.findByUsername("recycler").orElseThrow();
        GarbageItem item = itemRepository.findAll().get(0);
        LocalDateTime now = LocalDateTime.now();
        RecycleOrder order = new RecycleOrder();
        order.setOrderNo("RIT-" + tag + "-" + UUID.randomUUID().toString().substring(0, 8));
        order.setUserId(resident.getId());
        order.setRecyclerId(recycler.getId());
        order.setContactName(resident.getNickname());
        order.setContactPhone(resident.getPhone());
        order.setAddressDetail("自动化并发完成测试地址");
        order.setRegionCode("310000");
        order.setAppointmentDate(LocalDate.now().plusDays(1));
        order.setTimeSlot("14:00-18:00");
        order.setStatus("IN_PROGRESS");
        order.setEstimatedWeight(new BigDecimal("2.00"));
        order.setPointsAwarded(0);
        order.setAcceptedAt(now.minusMinutes(20));
        order.setStartedAt(now.minusMinutes(10));
        RecycleOrder saved = orderRepository.save(order);

        OrderItem line = new OrderItem();
        line.setOrderId(saved.getId());
        line.setItemId(item.getId());
        line.setItemName(item.getName());
        line.setCategoryName("可回收物");
        line.setEstimatedWeight(new BigDecimal("2.00"));
        line.setPointsPerKg(new BigDecimal("8.00"));
        OrderItem savedLine = orderItemRepository.save(line);
        LoginUser recyclerLogin = new LoginUser(recycler.getId(), recycler.getUsername(),
                recycler.getNickname(), recycler.getRole());
        return new Fixture(saved, List.of(savedLine), resident, recyclerLogin);
    }

    private record Fixture(RecycleOrder order, List<OrderItem> lines, User resident, LoginUser recyclerLogin) {
    }
}
