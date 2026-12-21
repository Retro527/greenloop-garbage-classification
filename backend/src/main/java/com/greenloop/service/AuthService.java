package com.greenloop.service;

import com.greenloop.common.BizException;
import com.greenloop.domain.DomainConstants;
import com.greenloop.domain.User;
import com.greenloop.repository.UserRepository;
import com.greenloop.security.JwtService;
import com.greenloop.web.Dtos;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final PointsService pointsService;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder,
                       JwtService jwtService, PointsService pointsService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.pointsService = pointsService;
    }

    @Transactional
    public Dtos.AuthView register(Dtos.RegisterRequest request) {
        if (userRepository.existsByUsername(request.username())) {
            throw BizException.conflict(40903, "用户名已被占用");
        }
        String role = request.role() == null || request.role().isBlank()
                ? DomainConstants.Role.USER : request.role();
        if (!DomainConstants.Role.USER.equals(role) && !DomainConstants.Role.RECYCLER.equals(role)) {
            throw BizException.badRequest("只能注册居民或回收员账号");
        }
        User user = new User();
        user.setUsername(request.username().trim());
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setNickname(request.nickname().trim());
        user.setPhone(request.phone());
        user.setRole(role);
        user.setRegionCode("310000");
        user.setStatus(1);
        User saved = userRepository.save(user);
        if (DomainConstants.Role.USER.equals(role)) {
            pointsService.ensureAccount(saved.getId());
        }
        return new Dtos.AuthView(jwtService.generate(saved), toView(saved));
    }

    public Dtos.AuthView login(Dtos.LoginRequest request) {
        User user = userRepository.findByUsername(request.username().trim())
                .orElseThrow(() -> BizException.unauthorized("用户名或密码错误"));
        if (user.getStatus() == null || user.getStatus() != 1) {
            throw BizException.unauthorized("账号已被禁用，请联系管理员");
        }
        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw BizException.unauthorized("用户名或密码错误");
        }
        return new Dtos.AuthView(jwtService.generate(user), toView(user));
    }

    public User requireUser(Long userId) {
        return userRepository.findById(userId)
                .filter(u -> u.getStatus() != null && u.getStatus() == 1)
                .orElseThrow(() -> BizException.unauthorized("账号状态异常，请重新登录"));
    }

    public Dtos.UserView toView(User user) {
        return new Dtos.UserView(user.getId(), user.getUsername(), user.getNickname(),
                user.getPhone(), user.getRole(), user.getRegionCode());
    }
}
