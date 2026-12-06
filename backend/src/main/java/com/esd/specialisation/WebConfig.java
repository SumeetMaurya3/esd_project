package com.esd.specialisation;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** Authentication (valid session) and RBAC (ADMIN-only endpoints) for every /api call except Google login. */
@Configuration
public class WebConfig implements WebMvcConfigurer {
    private final AuthService auth;

    public WebConfig(AuthService auth) { this.auth = auth; }

    static String token(HttpServletRequest r) {
        String h = r.getHeader("Authorization");
        return h != null && h.startsWith("Bearer ") ? h.substring(7) : null;
    }

    @Override
    public void addInterceptors(InterceptorRegistry reg) {
        reg.addInterceptor(new HandlerInterceptor() {
            @Override
            public boolean preHandle(HttpServletRequest req, HttpServletResponse res, Object handler) {
                if ("OPTIONS".equals(req.getMethod())) return true;
                Session s = auth.session(token(req));
                if (s == null) throw new ApiException(401, "Please sign in again");
                String path = req.getRequestURI();
                boolean adminOnly = path.startsWith("/api/specialisations") || path.startsWith("/api/filters");
                if (adminOnly && !"ADMIN".equals(s.role()))
                    throw new ApiException(403, "Access denied: only admin department employees can view specialisations");
                req.setAttribute("session", s);
                return true;
            }
        }).addPathPatterns("/api/**").excludePathPatterns("/api/auth/google");
    }
}
