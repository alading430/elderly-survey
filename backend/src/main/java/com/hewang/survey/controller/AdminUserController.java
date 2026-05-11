package com.hewang.survey.controller;

import com.hewang.survey.dto.ApiResponse;
import com.hewang.survey.model.AdminUser;
import com.hewang.survey.repository.AdminUserRepository;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 管理端用户管理（需要在 SecurityConfig 中加白名单前缀 /api/admin/）
 */
@RestController
@RequestMapping("/api/admin")
public class AdminUserController {

    private final AdminUserRepository adminUserRepository;

    public AdminUserController(AdminUserRepository adminUserRepository) {
        this.adminUserRepository = adminUserRepository;
    }

    /**
     * 获取当前登录用户信息
     */
    @GetMapping("/me")
    public ApiResponse<Map<String, Object>> me(@RequestAttribute("currentUser") AdminUser user) {
        Map<String, Object> info = new HashMap<>();
        info.put("id", user.getId());
        info.put("username", user.getUsername());
        info.put("name", user.getName());
        info.put("role", user.getRole());
        return ApiResponse.success(info);
    }

    /**
     * 获取所有用户列表（仅 super_admin 可用）
     */
    @GetMapping("/users")
    public ApiResponse<List<AdminUser>> listUsers(@RequestAttribute("currentUser") AdminUser user) {
        if (!"super_admin".equals(user.getRole())) {
            return ApiResponse.error(403, "无权限");
        }
        // 不返回密码
        List<AdminUser> users = adminUserRepository.findAll();
        users.forEach(u -> u.setPassword(null));
        return ApiResponse.success(users);
    }

    /**
     * 创建用户
     */
    @PostMapping("/users")
    public ApiResponse<AdminUser> createUser(@RequestBody AdminUser newUser,
                                             @RequestAttribute("currentUser") AdminUser currentUser) {
        if (!"super_admin".equals(currentUser.getRole())) {
            return ApiResponse.error(403, "无权限");
        }
        if (adminUserRepository.findByUsername(newUser.getUsername()).isPresent()) {
            return ApiResponse.error(400, "用户名已存在");
        }
        newUser.setId(null);
        if (newUser.getRole() == null || newUser.getRole().isBlank()) {
            newUser.setRole("admin");
        }
        AdminUser saved = adminUserRepository.save(newUser);
        saved.setPassword(null);
        return ApiResponse.success(saved);
    }

    /**
     * 更新用户
     */
    @PutMapping("/users/{id}")
    public ApiResponse<AdminUser> updateUser(@PathVariable Long id,
                                             @RequestBody AdminUser updates,
                                             @RequestAttribute("currentUser") AdminUser currentUser) {
        if (!"super_admin".equals(currentUser.getRole())) {
            return ApiResponse.error(403, "无权限");
        }
        var opt = adminUserRepository.findById(id);
        if (opt.isEmpty()) {
            return ApiResponse.error(404, "用户不存在");
        }
        AdminUser existing = opt.get();
        if (updates.getName() != null) existing.setName(updates.getName());
        if (updates.getPassword() != null && !updates.getPassword().isBlank()) existing.setPassword(updates.getPassword());
        if (updates.getRole() != null) existing.setRole(updates.getRole());
        AdminUser saved = adminUserRepository.save(existing);
        saved.setPassword(null);
        return ApiResponse.success(saved);
    }

    /**
     * 删除用户
     */
    @DeleteMapping("/users/{id}")
    public ApiResponse<Void> deleteUser(@PathVariable Long id,
                                        @RequestAttribute("currentUser") AdminUser currentUser) {
        if (!"super_admin".equals(currentUser.getRole())) {
            return ApiResponse.error(403, "无权限");
        }
        if (currentUser.getId().equals(id)) {
            return ApiResponse.error(400, "不能删除自己");
        }
        adminUserRepository.deleteById(id);
        return ApiResponse.success(null);
    }

    /**
     * 修改密码
     */
    @PutMapping("/change-password")
    public ApiResponse<Void> changePassword(@RequestBody Map<String, String> body,
                                            @RequestAttribute("currentUser") AdminUser user) {
        String oldPwd = body.get("oldPassword");
        String newPwd = body.get("newPassword");
        if (oldPwd == null || newPwd == null || newPwd.length() < 6) {
            return ApiResponse.error(400, "密码至少6位");
        }
        if (!user.getPassword().equals(oldPwd)) {
            return ApiResponse.error(400, "原密码错误");
        }
        user.setPassword(newPwd);
        adminUserRepository.save(user);
        return ApiResponse.success(null);
    }
}
