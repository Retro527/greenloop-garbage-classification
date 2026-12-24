package com.greenloop.service;

import com.greenloop.common.BizException;
import com.greenloop.domain.MallOrder;
import com.greenloop.domain.Product;
import com.greenloop.repository.MallOrderRepository;
import com.greenloop.repository.ProductRepository;
import com.greenloop.security.LoginUser;
import com.greenloop.web.Dtos;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class MallService {
    private final ProductRepository productRepository;
    private final MallOrderRepository mallOrderRepository;
    private final PointsService pointsService;
    private final MessageService messageService;

    public MallService(ProductRepository productRepository, MallOrderRepository mallOrderRepository,
                       PointsService pointsService, MessageService messageService) {
        this.productRepository = productRepository;
        this.mallOrderRepository = mallOrderRepository;
        this.pointsService = pointsService;
        this.messageService = messageService;
    }

    public List<Dtos.ProductView> products() {
        return productRepository.findByStatusOrderBySortAsc(1).stream()
                .map(this::toView).toList();
    }

    public List<Dtos.MallOrderView> myOrders(Long userId) {
        return mallOrderRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(this::toView).toList();
    }

    @Transactional
    public Dtos.MallOrderView redeem(LoginUser user, Dtos.RedeemRequest request) {
        if (!"USER".equals(user.role())) {
            throw BizException.forbidden("只有居民可以兑换商品");
        }
        Product product = productRepository.findById(request.productId())
                .filter(p -> p.getStatus() != null && p.getStatus() == 1)
                .orElseThrow(() -> BizException.notFound("商品不存在或已下架"));
        int qty = request.quantity();
        int cost = product.getPointsPrice() * qty;
        if (product.getStock() < qty) {
            throw BizException.conflict(40902, "库存不足");
        }
        int stockUpdated = productRepository.deductStock(product.getId(), qty);
        if (stockUpdated == 0) {
            throw BizException.conflict(40902, "库存不足，请刷新后重试");
        }

        MallOrder order = new MallOrder();
        order.setOrderNo("M" + System.currentTimeMillis());
        order.setUserId(user.id());
        order.setProductId(product.getId());
        order.setProductName(product.getName());
        order.setPointsCost(cost);
        order.setQuantity(qty);
        order.setStatus("CREATED");
        order.setReceiverName(request.receiverName());
        order.setReceiverPhone(request.receiverPhone());
        order.setAddressDetail(request.addressDetail());
        MallOrder saved = mallOrderRepository.save(order);
        pointsService.deduct(user.id(), cost, "MALL:" + saved.getId(), saved.getId(), "积分商城兑换");
        messageService.send(user.id(), "MALL", "兑换成功",
                "已兑换 " + product.getName() + " × " + qty + "，消耗 " + cost + " 积分。", "MALL", saved.getId());
        return toView(saved);
    }

    public Dtos.ProductView toView(Product p) {
        return new Dtos.ProductView(p.getId(), p.getName(), p.getDescription(), p.getPointsPrice(),
                p.getStock(), p.getStatus(), p.getImageUrl(), p.getSort());
    }

    private Dtos.MallOrderView toView(MallOrder o) {
        return new Dtos.MallOrderView(o.getId(), o.getOrderNo(), o.getProductId(), o.getProductName(),
                o.getPointsCost(), o.getQuantity(), o.getStatus(), o.getReceiverName(),
                o.getReceiverPhone(), o.getAddressDetail(), o.getCreatedAt());
    }
}
