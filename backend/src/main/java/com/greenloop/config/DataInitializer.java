package com.greenloop.config;

import com.greenloop.domain.*;
import com.greenloop.repository.*;
import com.greenloop.service.MessageService;
import com.greenloop.service.PointsService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Component
public class DataInitializer implements ApplicationRunner {
    private final UserRepository userRepository;
    private final CategoryRepository categoryRepository;
    private final GarbageItemRepository itemRepository;
    private final AddressRepository addressRepository;
    private final ProductRepository productRepository;
    private final RecycleOrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final OrderStatusLogRepository logRepository;
    private final PasswordEncoder passwordEncoder;
    private final PointsService pointsService;
    private final MessageService messageService;

    public DataInitializer(UserRepository userRepository, CategoryRepository categoryRepository,
                           GarbageItemRepository itemRepository, AddressRepository addressRepository,
                           ProductRepository productRepository, RecycleOrderRepository orderRepository,
                           OrderItemRepository orderItemRepository, OrderStatusLogRepository logRepository,
                           PasswordEncoder passwordEncoder, PointsService pointsService, MessageService messageService) {
        this.userRepository = userRepository;
        this.categoryRepository = categoryRepository;
        this.itemRepository = itemRepository;
        this.addressRepository = addressRepository;
        this.productRepository = productRepository;
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.logRepository = logRepository;
        this.passwordEncoder = passwordEncoder;
        this.pointsService = pointsService;
        this.messageService = messageService;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (userRepository.count() > 0) {
            return;
        }
        User admin = user("admin", "admin123", "绿循管理员", "13800000000", DomainConstants.Role.ADMIN);
        User user = user("user", "user123", "小林", "13800000001", DomainConstants.Role.USER);
        User user2 = user("user2", "user123", "小周", "13800000002", DomainConstants.Role.USER);
        User recycler = user("recycler", "recycler123", "王师傅", "13900000001", DomainConstants.Role.RECYCLER);
        User recycler2 = user("recycler2", "recycler123", "李师傅", "13900000002", DomainConstants.Role.RECYCLER);

        Category recycle = category("RECYCLE", "可回收物", "#2F7D59", "8.00", "纸箱、塑料、金属、玻璃、织物等可循环利用的物品", 1);
        Category hazardous = category("HAZARDOUS", "有害垃圾", "#C2413B", "0.00", "电池、灯管、药品、油漆等对人体或环境有害的物品", 2);
        Category kitchen = category("KITCHEN", "厨余垃圾", "#D97706", "5.00", "剩菜剩饭、果皮、茶渣等易腐烂的生物质废弃物", 3);
        Category other = category("OTHER", "其他垃圾", "#64748B", "0.00", "纸巾、陶瓷、一次性餐具等难以回收的废弃物", 4);

        item(recycle, "纸箱", "纸板,快递箱,瓦楞纸", "请压扁后投放，保持干燥，不要混入油污纸箱。");
        item(recycle, "塑料瓶", "矿泉水瓶,饮料瓶,PET瓶", "请倒空液体、压扁瓶身，瓶盖可一起回收。");
        item(recycle, "易拉罐", "铝罐,可乐罐,金属罐", "请倒空并简单冲洗，避免残留液体。");
        item(recycle, "旧衣服", "旧衣物,纺织物,床单", "请清洗干净、打包投放；破损严重的归入其他垃圾。");
        item(recycle, "旧书报", "报纸,书本,杂志", "保持干燥，捆扎后投放；塑料封皮请拆除。");
        item(recycle, "玻璃瓶", "玻璃罐,酒瓶,调味瓶", "请小心轻放，破损玻璃请包好后再投放。");
        item(recycle, "快递纸袋", "纸袋,包装纸", "去除胶带和塑料内衬后压扁投放。");
        item(recycle, "金属锅", "铁锅,不锈钢锅,炊具", "请清空食物残渣，体积过大时预约上门回收。");

        item(hazardous, "电池", "充电电池,纽扣电池,锂电池", "请单独存放，投入有害垃圾红色收集容器。");
        item(hazardous, "灯管", "荧光灯,节能灯,日光灯", "含有汞，请勿打碎，连同包装轻放。");
        item(hazardous, "过期药品", "药片,胶囊,药水", "请连同包装一起投放，不要冲入下水道。");
        item(hazardous, "油漆桶", "涂料桶,油漆罐", "密封后投放，避免泄漏。");
        item(hazardous, "杀虫剂", "喷雾,农药,除草剂", "请勿挤压或刺穿罐体。");
        item(hazardous, "水银温度计", "体温计,汞温度计", "破损时请勿直接接触，按有害垃圾处理。");

        item(kitchen, "剩菜剩饭", "剩饭,剩菜,餐厨垃圾", "请沥干水分，去除塑料袋、餐盒等包装。");
        item(kitchen, "果皮", "果壳,水果皮,香蕉皮", "请沥干水分后投放，榴莲壳等硬壳归入其他垃圾。");
        item(kitchen, "茶叶渣", "咖啡渣,茶包", "请沥干水分；茶包外袋按材质另行分类。");
        item(kitchen, "鸡蛋壳", "蛋壳,鸡蛋皮", "请沥干后投放。");
        item(kitchen, "过期食品", "变质食物,过期零食", "请去除包装，沥干水分后投放。");
        item(kitchen, "榴莲壳", "榴莲皮,榴莲核", "质地坚硬，归入其他垃圾，不要投入厨余桶。");

        item(other, "纸巾", "卫生纸,餐巾纸,湿巾", "纸巾遇水易溶，不可回收，请投入其他垃圾。");
        item(other, "奶茶杯", "珍珠奶茶杯,饮料杯", "请倒空液体；杯身与吸管通常归入其他垃圾。");
        item(other, "陶瓷碎片", "瓷碗,瓷杯,花盆", "请包裹后投放，避免划伤清运人员。");
        item(other, "一次性餐具", "塑料勺,叉子,餐盒", "请去除食物残渣后投放。");
        item(other, "烟头", "烟蒂,香烟头", "请确认完全熄灭后投放。");
        item(other, "大骨头", "猪骨,牛骨,筒骨", "质地坚硬，归入其他垃圾，不要投入厨余桶。");
        item(other, "创可贴", "口罩,棉签,绷带", "请密封后投放，避免污染。");

        Address addr1 = address(user, "小林", "13800000001", "上海市浦东新区绿苑小区 3 号楼 502", true);
        Address addr2 = address(user, "小林", "13800000001", "上海市浦东新区绿苑小区 1 号楼 101", false);
        Address addr3 = address(user2, "小周", "13800000002", "上海市徐汇区梧桐里 8 号楼 302", true);
        Address addr4 = address(recycler, "王师傅", "13900000001", "上海市浦东新区回收站", true);
        Address addr5 = address(recycler2, "李师傅", "13900000002", "上海市徐汇区回收站", true);

        product("环保帆布袋", "加厚棉质，买菜购物都能用", 80, 50, 1);
        product("洗衣凝珠", "浓缩配方，一盒 30 颗", 120, 30, 2);
        product("多肉绿植", "随机品种，含小花盆", 150, 20, 3);
        product("可降解垃圾袋", "45×50cm，一卷 30 只", 60, 100, 4);
        product("社区咖啡券", "合作咖啡馆中杯饮品一杯", 90, 60, 5);
        product("护手霜", "植物配方，50ml", 100, 40, 6);

        pointsService.award(user.getId(), 3000, "WELCOME:" + user.getId(), null, "新用户环保积分");
        pointsService.award(user2.getId(), 1500, "WELCOME:" + user2.getId(), null, "新用户环保积分");

        RecycleOrder pending = order(user, null, DomainConstants.OrderStatus.PENDING,
                LocalDate.now().plusDays(1), "14:00-18:00", "3.20", null, 0, "纸箱较多，请带大袋子", addr1);
        addItem(pending, itemRepository.findAll().stream().filter(i -> i.getName().equals("纸箱")).findFirst().orElseThrow(), "2.00");
        addItem(pending, itemRepository.findAll().stream().filter(i -> i.getName().equals("塑料瓶")).findFirst().orElseThrow(), "1.20");
        log(pending, null, DomainConstants.OrderStatus.PENDING, user, "居民提交回收预约");

        RecycleOrder accepted = order(user2, recycler2, DomainConstants.OrderStatus.ACCEPTED,
                LocalDate.now().plusDays(2), "09:00-12:00", "2.00", null, 0, "旧书报和纸箱", addr3);
        addItem(accepted, itemRepository.findAll().stream().filter(i -> i.getName().equals("旧书报")).findFirst().orElseThrow(), "1.00");
        addItem(accepted, itemRepository.findAll().stream().filter(i -> i.getName().equals("纸箱")).findFirst().orElseThrow(), "1.00");
        accepted.setAcceptedAt(LocalDateTime.now().minusHours(2));
        orderRepository.save(accepted);
        log(accepted, DomainConstants.OrderStatus.PENDING, DomainConstants.OrderStatus.ACCEPTED, recycler2, "回收员接单");

        RecycleOrder completed = order(user, recycler, DomainConstants.OrderStatus.COMPLETED,
                LocalDate.now().minusDays(2), "14:00-18:00", "4.50", "4.50", 31, "已完成演示订单", addr1);
        addItem(completed, itemRepository.findAll().stream().filter(i -> i.getName().equals("纸箱")).findFirst().orElseThrow(), "3.00", "3.00");
        addItem(completed, itemRepository.findAll().stream().filter(i -> i.getName().equals("鸡蛋壳")).findFirst().orElseThrow(), "1.50", "1.50");
        completed.setAcceptedAt(LocalDateTime.now().minusDays(2).minusHours(3));
        completed.setStartedAt(LocalDateTime.now().minusDays(2).minusHours(2));
        completed.setCompletedAt(LocalDateTime.now().minusDays(2).minusHours(1));
        orderRepository.save(completed);
        log(completed, DomainConstants.OrderStatus.PENDING, DomainConstants.OrderStatus.ACCEPTED, recycler, "回收员接单");
        log(completed, DomainConstants.OrderStatus.ACCEPTED, DomainConstants.OrderStatus.IN_PROGRESS, recycler, "到达现场，开始称重");
        log(completed, DomainConstants.OrderStatus.IN_PROGRESS, DomainConstants.OrderStatus.COMPLETED, recycler, "完成回收，实际重量 4.5kg");
        pointsService.award(user.getId(), 31, "ORDER:" + completed.getId(), completed.getId(), "回收订单完成奖励");

        messageService.send(user.getId(), "SYSTEM", "欢迎来到绿循",
                "查分类、约回收、赚积分，让每一次分类都有回响。", "SYSTEM", null);
        messageService.send(user2.getId(), "SYSTEM", "欢迎来到绿循",
                "你有一笔回收预约正在等待回收员接单。", "SYSTEM", null);
        messageService.send(recycler.getId(), "SYSTEM", "欢迎回来，王师傅",
                "接单大厅有新订单，记得及时查看。", "SYSTEM", null);
        messageService.send(recycler2.getId(), "SYSTEM", "欢迎回来，李师傅",
                "接单大厅有新订单，记得及时查看。", "SYSTEM", null);
        messageService.send(admin.getId(), "SYSTEM", "系统已初始化",
                "演示账号、分类知识库、商品与订单数据已准备完成。", "SYSTEM", null);
    }

    private User user(String username, String password, String nickname, String phone, String role) {
        User u = new User();
        u.setUsername(username);
        u.setPassword(passwordEncoder.encode(password));
        u.setNickname(nickname);
        u.setPhone(phone);
        u.setRole(role);
        u.setRegionCode("310000");
        u.setStatus(1);
        return userRepository.save(u);
    }

    private Category category(String code, String name, String color, String points, String desc, int sort) {
        Category c = new Category();
        c.setCode(code);
        c.setName(name);
        c.setColor(color);
        c.setPointsPerKg(new BigDecimal(points));
        c.setDescription(desc);
        c.setSort(sort);
        c.setStatus(1);
        return categoryRepository.save(c);
    }

    private void item(Category category, String name, String alias, String tips) {
        GarbageItem i = new GarbageItem();
        i.setCategoryId(category.getId());
        i.setName(name);
        i.setAlias(alias);
        i.setTips(tips);
        i.setStatus(1);
        i.setSearchCount(0);
        itemRepository.save(i);
    }

    private Address address(User user, String contact, String phone, String detail, boolean isDefault) {
        Address a = new Address();
        a.setUserId(user.getId());
        a.setContactName(contact);
        a.setPhone(phone);
        a.setDetail(detail);
        a.setIsDefault(isDefault);
        return addressRepository.save(a);
    }

    private void product(String name, String desc, int price, int stock, int sort) {
        Product p = new Product();
        p.setName(name);
        p.setDescription(desc);
        p.setPointsPrice(price);
        p.setStock(stock);
        p.setStatus(1);
        p.setSort(sort);
        productRepository.save(p);
    }

    private RecycleOrder order(User user, User recycler, String status, LocalDate date, String slot,
                               String estimated, String actual, int points, String remark, Address address) {
        RecycleOrder o = new RecycleOrder();
        o.setOrderNo("R" + System.currentTimeMillis() + (int) (Math.random() * 90 + 10));
        o.setUserId(user.getId());
        o.setRecyclerId(recycler == null ? null : recycler.getId());
        o.setContactName(address.getContactName());
        o.setContactPhone(address.getPhone());
        o.setAddressDetail(address.getDetail());
        o.setRegionCode("310000");
        o.setAppointmentDate(date);
        o.setTimeSlot(slot);
        o.setStatus(status);
        o.setEstimatedWeight(new BigDecimal(estimated));
        o.setActualWeight(actual == null ? null : new BigDecimal(actual));
        o.setPointsAwarded(points);
        o.setRemark(remark);
        if (DomainConstants.OrderStatus.COMPLETED.equals(status)) {
            o.setAcceptedAt(LocalDateTime.now().minusDays(2).minusHours(3));
            o.setStartedAt(LocalDateTime.now().minusDays(2).minusHours(2));
            o.setCompletedAt(LocalDateTime.now().minusDays(2).minusHours(1));
        }
        return orderRepository.save(o);
    }

    private void addItem(RecycleOrder order, GarbageItem item, String weight) {
        addItem(order, item, weight, null);
    }

    private void addItem(RecycleOrder order, GarbageItem item, String estimated, String actual) {
        Category category = categoryRepository.findById(item.getCategoryId()).orElseThrow();
        OrderItem oi = new OrderItem();
        oi.setOrderId(order.getId());
        oi.setItemId(item.getId());
        oi.setItemName(item.getName());
        oi.setCategoryName(category.getName());
        oi.setEstimatedWeight(new BigDecimal(estimated));
        oi.setActualWeight(actual == null ? null : new BigDecimal(actual));
        oi.setPointsPerKg(category.getPointsPerKg());
        orderItemRepository.save(oi);
    }

    private void log(RecycleOrder order, String from, String to, User operator, String remark) {
        OrderStatusLog log = new OrderStatusLog();
        log.setOrderId(order.getId());
        log.setFromStatus(from);
        log.setToStatus(to);
        log.setOperatorId(operator.getId());
        log.setOperatorRole(operator.getRole());
        log.setRemark(remark);
        logRepository.save(log);
    }
}
