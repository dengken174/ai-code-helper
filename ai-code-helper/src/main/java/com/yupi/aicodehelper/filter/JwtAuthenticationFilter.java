package com.yupi.aicodehelper.filter;

import cn.hutool.core.util.StrUtil;
import com.yupi.aicodehelper.entity.User;
import com.yupi.aicodehelper.service.UserService;
import com.yupi.aicodehelper.utils.JwtTokenUtil;
import com.yupi.aicodehelper.utils.UserHolder;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * JWT 认证过滤器（最终稳定版）
 */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final Logger log =
            LoggerFactory.getLogger(JwtAuthenticationFilter.class);

    private static final List<String> SKIP_PATHS = Arrays.asList(
            "/ai/chat/**",
            "/api/ai/chat/**",
            "/ai/hash-password",
            "/api/ai/hash-password",
            "/user/login",
            "/api/user/login",
            "/user/register",
            "/api/user/register",
            "/user/logout",
            "/api/user/logout"
    );

    private static final AntPathMatcher PATH_MATCHER =
            new AntPathMatcher();

    @Autowired
    private JwtTokenUtil jwtTokenUtil;

    @Autowired
    @Lazy
    private UserDetailsService userDetailsService;

    @Autowired
    @Lazy
    private UserService userService;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain chain
    ) throws ServletException, IOException {

        String uri = request.getRequestURI();
        log.debug("[JWT] request uri = {}", uri);

        // 1️⃣ 跳过白名单
        if (isSkipPath(uri)) {
            chain.doFilter(request, response);
            return;
        }

        // 2️⃣ 读取 token
        String token = getToken(request);

        // 3️⃣ 没 token = 匿名用户，直接放行
        if (StrUtil.isBlank(token)) {
            chain.doFilter(request, response);
            return;
        }

        try {
            String username = jwtTokenUtil.getUsernameFromToken(token);

            if (StrUtil.isBlank(username)
                    || SecurityContextHolder.getContext().getAuthentication() != null) {
                chain.doFilter(request, response);
                return;
            }

            UserDetails userDetails =
                    userDetailsService.loadUserByUsername(username);

            // 4️⃣ token 不合法 → 忽略，交给 Security 决定
            if (!jwtTokenUtil.validateToken(token, userDetails)) {
                chain.doFilter(request, response);
                return;
            }

            // 5️⃣ 合法 token → 写入上下文
            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(
                            userDetails,
                            null,
                            userDetails.getAuthorities()
                    );

            authentication.setDetails(
                    new WebAuthenticationDetailsSource()
                            .buildDetails(request)
            );

            SecurityContextHolder.getContext()
                    .setAuthentication(authentication);

            Optional<User> userOpt = userService.getByUsername(username);
            userOpt.ifPresent(UserHolder::setUser);

        } catch (Exception e) {
            log.warn("[JWT] token 解析失败：{}", e.getMessage());
            SecurityContextHolder.clearContext();
        }

        chain.doFilter(request, response);
    }

    private boolean isSkipPath(String uri) {
        return SKIP_PATHS.stream()
                .anyMatch(p -> PATH_MATCHER.match(p, uri) || (p.endsWith("/**") && uri.startsWith(p.replace("/**", ""))));
    }

    private String getToken(HttpServletRequest request) {
        String auth = request.getHeader("Authorization");
        if (StrUtil.isNotBlank(auth) && auth.startsWith("Bearer ")) {
            return auth.substring(7);
        }
        return null;
    }
}
