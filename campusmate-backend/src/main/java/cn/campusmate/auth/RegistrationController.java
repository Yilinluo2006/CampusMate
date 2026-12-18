package cn.campusmate.auth;

import cn.campusmate.common.Result;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.*;

@RestController
public class RegistrationController {
    private final RegistrationService service;

    public RegistrationController(RegistrationService service) {
        this.service = service;
    }

    public record Registration(
        @NotBlank(message = "请填写用户名")
        @Pattern(regexp = "[A-Za-z0-9_]{4,32}", message = "用户名须为 4 到 32 位字母、数字或下划线") String username,
        @NotBlank(message = "请填写密码")
        @Size(min = 8, max = 72, message = "密码长度须为 8 到 72 位") String password,
        @NotBlank(message = "请填写昵称")
        @Size(max = 48, message = "昵称过长") String nickname) {}

    @Operation(summary = "注册普通用户，返回用户 ID")
    @PostMapping("/api/auth/register")
    public Result<Long> register(@Valid @RequestBody Registration input) {
        return Result.ok(service.register(input.username(), input.password(), input.nickname()));
    }
}
