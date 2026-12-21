package com.greenloop.service;

import com.greenloop.common.BizException;
import com.greenloop.domain.Category;
import com.greenloop.domain.GarbageItem;
import com.greenloop.repository.CategoryRepository;
import com.greenloop.repository.GarbageItemRepository;
import com.greenloop.web.Dtos;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ClassifyService {
    private final CategoryRepository categoryRepository;
    private final GarbageItemRepository itemRepository;

    public ClassifyService(CategoryRepository categoryRepository, GarbageItemRepository itemRepository) {
        this.categoryRepository = categoryRepository;
        this.itemRepository = itemRepository;
    }

    public List<Dtos.CategoryView> categories() {
        return categoryRepository.findAllByOrderBySortAsc().stream()
                .filter(c -> c.getStatus() != null && c.getStatus() == 1)
                .map(this::toCategoryView).toList();
    }

    public List<Dtos.CategoryView> allCategories() {
        return categoryRepository.findAllByOrderBySortAsc().stream().map(this::toCategoryView).toList();
    }

    public List<Dtos.ItemView> items(String keyword, Long categoryId) {
        String kw = keyword == null ? "" : keyword.trim();
        return itemRepository.search(kw, categoryId).stream()
                .map(this::toItemView).toList();
    }

    public Dtos.ItemView item(Long id) {
        GarbageItem item = itemRepository.findById(id)
                .filter(i -> i.getStatus() != null && i.getStatus() == 1)
                .orElseThrow(() -> BizException.notFound("垃圾条目不存在"));
        return toItemView(item);
    }

    @Transactional
    public Dtos.ClassifyResult classify(String text) {
        String keyword = text == null ? "" : text.trim();
        if (keyword.isEmpty()) {
            throw BizException.badRequest("请输入要查询的物品");
        }
        List<GarbageItem> found = itemRepository.search(keyword, null);
        if (!found.isEmpty()) {
            GarbageItem first = found.get(0);
            first.setSearchCount(first.getSearchCount() + 1);
            itemRepository.save(first);
            String tip = "已找到 " + found.size() + " 个相关条目，点击查看投放提示";
            return new Dtos.ClassifyResult(keyword, found.stream().map(this::toItemView).toList(), tip);
        }
        Category other = categoryRepository.findByCode("OTHER").orElse(null);
        String tip = other == null
                ? "暂未收录该物品，建议按“其他垃圾”处理，或咨询当地分类指南。"
                : "暂未收录该物品，建议按“" + other.getName() + "”处理，或咨询当地分类指南。";
        return new Dtos.ClassifyResult(keyword, List.of(), tip);
    }

    public Dtos.CategoryView toCategoryView(Category c) {
        return new Dtos.CategoryView(c.getId(), c.getCode(), c.getName(), c.getColor(),
                c.getPointsPerKg(), c.getDescription(), c.getSort());
    }

    public Dtos.ItemView toItemView(GarbageItem item) {
        Category category = categoryRepository.findById(item.getCategoryId()).orElse(null);
        return new Dtos.ItemView(item.getId(), item.getCategoryId(),
                category == null ? "未分类" : category.getName(),
                category == null ? "#94a3b8" : category.getColor(),
                item.getName(), item.getAlias(), item.getTips(), item.getStatus(), item.getSearchCount());
    }

    public Map<Long, Dtos.ItemView> itemViewMap(List<Long> ids) {
        return itemRepository.findAllById(ids).stream()
                .collect(Collectors.toMap(GarbageItem::getId, this::toItemView, (a, b) -> a));
    }

    public Function<Long, String> categoryNameResolver() {
        Map<Long, String> names = categoryRepository.findAll().stream()
                .collect(Collectors.toMap(Category::getId, Category::getName));
        return id -> names.getOrDefault(id, "未分类");
    }
}
