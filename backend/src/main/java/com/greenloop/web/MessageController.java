package com.greenloop.web;

import com.greenloop.common.ApiResponse;
import com.greenloop.security.LoginUser;
import com.greenloop.service.MessageService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/messages")
public class MessageController {
    private final MessageService messageService;

    public MessageController(MessageService messageService) {
        this.messageService = messageService;
    }

    @GetMapping
    public ApiResponse<List<Dtos.MessageView>> list(@AuthenticationPrincipal LoginUser user) {
        return ApiResponse.ok(messageService.list(user.id()));
    }

    @GetMapping("/unread-count")
    public ApiResponse<Dtos.UnreadView> unread(@AuthenticationPrincipal LoginUser user) {
        return ApiResponse.ok(new Dtos.UnreadView(messageService.unread(user.id())));
    }

    @PutMapping("/{id}/read")
    public ApiResponse<Void> read(@AuthenticationPrincipal LoginUser user, @PathVariable Long id) {
        messageService.markRead(user.id(), id);
        return ApiResponse.ok();
    }

    @PutMapping("/read-all")
    public ApiResponse<Void> readAll(@AuthenticationPrincipal LoginUser user) {
        messageService.markAllRead(user.id());
        return ApiResponse.ok();
    }
}
