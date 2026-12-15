package com.fitness.config.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fitness.common.api.Result;
import com.fitness.common.exception.BusinessException;
import com.fitness.service.AuthService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/** 解析 API 请求的 Bearer 令牌并设置请求身份。 */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    private static final String BEARER = "Bearer ";
    private static final Set<String> PUBLIC_POST_PATHS = Set.of(
            "/api/v1/auth/login", "/api/v1/auth/sms-login", "/api/v1/auth/register");
    private final AuthService authService;
    private final ObjectMapper mapper;

    public JwtAuthenticationFilter(AuthService authService, ObjectMapper mapper) {
        this.authService = authService;
        this.mapper = mapper;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        return !path.startsWith("/api/v1/")
                || ("POST".equals(request.getMethod()) && PUBLIC_POST_PATHS.contains(path));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        try {
            String header = request.getHeader(HttpHeaders.AUTHORIZATION);
            if (header == null || !header.regionMatches(true, 0, BEARER, 0, BEARER.length())
                    || header.length() == BEARER.length()) {
                throw BusinessException.unauthorized("请先登录");
            }
            request.setAttribute(LoginUser.ATTRIBUTE, authService.authenticate(header.substring(BEARER.length())));
        } catch (BusinessException error) {
            response.setStatus(error.getStatus().value());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            mapper.writeValue(response.getWriter(), Result.error(error.getStatus().value(), error.getMessage()));
            return;
        }
        chain.doFilter(request, response);
    }
}
