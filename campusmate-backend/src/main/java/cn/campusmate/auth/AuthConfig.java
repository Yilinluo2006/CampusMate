package cn.campusmate.auth;

import io.jsonwebtoken.JwtException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class AuthConfig implements WebMvcConfigurer, HandlerInterceptor {
    private final TokenService tokens;
    private final AccountMapper accounts;

    public AuthConfig(TokenService tokens, AccountMapper accounts) {
        this.tokens = tokens;
        this.accounts = accounts;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(this).addPathPatterns("/api/**")
                .excludePathPatterns("/api/auth/register", "/api/auth/login");
        registry.addInterceptor(new AdminGuard()).addPathPatterns("/api/admin/**");
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            throw unauthorized();
        }
        long id;
        try {
            id = tokens.verify(header.substring(7));
        } catch (JwtException | IllegalArgumentException ex) {
            throw unauthorized();
        }
        // 每次查询账号状态，使禁用和角色变动立即生效。
        Account account = accounts.selectById(id);
        if (account == null || !account.enabled) {
            throw unauthorized();
        }
        request.setAttribute("currentUser", new CurrentUser(id, account.username, account.roleCode));
        return true;
    }

    private ResponseStatusException unauthorized() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "请重新登录");
    }
}
