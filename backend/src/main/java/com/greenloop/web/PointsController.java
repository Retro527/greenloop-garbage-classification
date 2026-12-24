package com.greenloop.web;

import com.greenloop.common.ApiResponse;
import com.greenloop.security.LoginUser;
import com.greenloop.service.PointsService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/points")
public class PointsController {
    private final PointsService pointsService;

    public PointsController(PointsService pointsService) {
        this.pointsService = pointsService;
    }

    @GetMapping("/account")
    public ApiResponse<Dtos.PointsAccountView> account(@AuthenticationPrincipal LoginUser user) {
        return ApiResponse.ok(pointsService.accountView(user.id()));
    }

    @GetMapping("/logs")
    public ApiResponse<List<Dtos.PointsLogView>> logs(@AuthenticationPrincipal LoginUser user) {
        return ApiResponse.ok(pointsService.logs(user.id()));
    }
}
