package com.greenloop.web;

import com.greenloop.common.ApiResponse;
import com.greenloop.service.ClassifyService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class ClassifyController {
    private final ClassifyService classifyService;

    public ClassifyController(ClassifyService classifyService) {
        this.classifyService = classifyService;
    }

    @GetMapping("/categories")
    public ApiResponse<List<Dtos.CategoryView>> categories() {
        return ApiResponse.ok(classifyService.categories());
    }

    @GetMapping("/items")
    public ApiResponse<List<Dtos.ItemView>> items(@RequestParam(required = false) String keyword,
                                                  @RequestParam(required = false) Long categoryId) {
        return ApiResponse.ok(classifyService.items(keyword, categoryId));
    }

    @GetMapping("/items/{id}")
    public ApiResponse<Dtos.ItemView> item(@PathVariable Long id) {
        return ApiResponse.ok(classifyService.item(id));
    }

    @PostMapping("/classify/text")
    public ApiResponse<Dtos.ClassifyResult> classify(@Valid @RequestBody Dtos.TextRequest request) {
        return ApiResponse.ok(classifyService.classify(request.text()));
    }
}
