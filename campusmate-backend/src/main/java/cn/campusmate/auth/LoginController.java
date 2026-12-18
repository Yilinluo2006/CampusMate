package cn.campusmate.auth;

import cn.campusmate.common.Result;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.*;

@RestController
public class LoginController {
    private final LoginService service;

    public LoginController(LoginService service) {
        this.service = service;
    }

    public record Credentials(
        @NotBlank(message = "请填写用户名") @Size(max = 32) String username,
        @NotBlank(message = "请填写密码") @Size(max = 72) String password) {}
    public record LoginResult(String token, long userId, String username, String role) {}

    @Operation(summary = "登录并获取有效期为两小时的 JWT")
    @PostMapping("/api/auth/login")
    public Result<LoginResult> login(@Valid @RequestBody Credentials input) {
        return Result.ok(service.login(input));
    }
}
