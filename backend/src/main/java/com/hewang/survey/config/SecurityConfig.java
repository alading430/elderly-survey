package com.hewang.survey.config;

import com.hewang.survey.repository.AdminUserRepository;
import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Base64;
import java.util.List;

/**
 * 简单的 Basic Auth + 免认证路径白名单
 * 生产环境建议替换为 JWT/Sa-Token
 */
@Configuration
public class SecurityConfig {

    private final AdminUserRepository adminUserRepository;

    public SecurityConfig(AdminUserRepository adminUserRepository) {
        this.adminUserRepository = adminUserRepository;
    }

    // 免认证路径（所有方法）
    private static final List<String> PUBLIC_PATHS = List.of(
            "/api/ping",
            "/api/answers"       // POST 提交问卷答案
    );

    // 免认证 GET 路径前缀（H5填问卷用）
    private static final List<String> PUBLIC_GET_PREFIXES = List.of(
            "/api/surveys/",     // GET /api/surveys/{id} (填问卷时获取详情)
            "/api/templates/",   // GET /api/templates/
            "/api/analysis/"     // GET /api/analysis/{id} (分析结果公开)
    );

    // 精确匹配的免认证 GET 路径
    private static final List<String> PUBLIC_GET_EXACT = List.of(
            "/api/surveys"       // GET /api/surveys (已发布问卷列表)
    );

    // 注册 Filter
    //@Bean 改用 WebConfig 中的注册方式——直接使用 FilterRegistrationBean
    // 这里用 @Component 方式更容易控制，但为了方便，在 WebConfig 中注册
    // 更简洁：直接在 Application 中用 @ServletComponentScan 或 FilterRegistrationBean
    // 见 WebConfig 补充

    public OncePerRequestFilter authFilter() {
        return new OncePerRequestFilter() {
            @Override
            protected boolean shouldNotFilter(HttpServletRequest request) {
                String path = request.getRequestURI();
                String method = request.getMethod();

                    // 公开路径放行
                for (String p : PUBLIC_PATHS) {
                    if (path.equals("/api" + p) || path.equals(p)) {
                        return true;
                    }
                }

                // GET 公开路径（填问卷用）
                if ("GET".equalsIgnoreCase(method)) {
                    // 精确匹配
                    for (String exact : PUBLIC_GET_EXACT) {
                        if (path.equals(exact)) return true;
                    }
                    // 前缀匹配
                    for (String prefix : PUBLIC_GET_PREFIXES) {
                        if (path.startsWith(prefix)) return true;
                    }
                }

                // 所有其他 /api/ 路径需要认证
                if (path.startsWith("/api/")) {
                    return false;
                }

                return true; // 非 /api/ 路径不拦截
            }

            @Override
            protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
                    throws ServletException, IOException {

                String authHeader = request.getHeader("Authorization");

                if (authHeader == null || !authHeader.startsWith("Basic ")) {
                    response.setStatus(401);
                    response.setContentType("application/json;charset=utf-8");
                    response.getWriter().write("{\"code\":401,\"message\":\"请先登录\",\"data\":null}");
                    return;
                }

                try {
                    String base64 = authHeader.substring("Basic ".length());
                    String decoded = new String(Base64.getDecoder().decode(base64));
                    String[] parts = decoded.split(":", 2);
                    String username = parts[0];
                    String password = parts[1];

                    var userOpt = adminUserRepository.findByUsername(username);
                    if (userOpt.isEmpty() || !userOpt.get().getPassword().equals(password)) {
                        response.setStatus(401);
                        response.setContentType("application/json;charset=utf-8");
                        response.getWriter().write("{\"code\":401,\"message\":\"用户名或密码错误\",\"data\":null}");
                        return;
                    }

                    // 将用户信息存入 request attribute
                    request.setAttribute("currentUser", userOpt.get());
                    filterChain.doFilter(request, response);
                } catch (Exception e) {
                    response.setStatus(401);
                    response.setContentType("application/json;charset=utf-8");
                    response.getWriter().write("{\"code\":401,\"message\":\"认证失败\",\"data\":null}");
                }
            }
        };
    }
}
