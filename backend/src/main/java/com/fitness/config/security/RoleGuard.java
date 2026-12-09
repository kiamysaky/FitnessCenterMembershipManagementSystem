package com.fitness.config.security;

import com.fitness.common.exception.BusinessException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Arrays;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

/** 在请求绑定之前校验登录和控制器角色权限。 */
public class RoleGuard implements HandlerInterceptor {
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!(handler instanceof HandlerMethod method) || method.hasMethodAnnotation(PublicEndpoint.class)) {
            return true;
        }
        LoginUser user = (LoginUser) request.getAttribute(LoginUser.ATTRIBUTE);
        if (user == null) {
            throw BusinessException.unauthorized("请先登录");
        }
        RequireRoles roles = method.getMethodAnnotation(RequireRoles.class);
        if (roles == null) {
            roles = AnnotatedElementUtils.findMergedAnnotation(method.getBeanType(), RequireRoles.class);
        }
        if (roles != null && !Arrays.asList(roles.value()).contains(user.getRole())) {
            throw BusinessException.forbidden("无操作权限");
        }
        return true;
    }
}
