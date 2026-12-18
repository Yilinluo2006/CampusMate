package cn.campusmate.auth;

import cn.campusmate.common.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.web.bind.annotation.*;

@RestController
public class AccountController {
    @GetMapping("/api/users/me")
    @Operation(summary = "获取当前账号", security = @SecurityRequirement(name = "bearerAuth"))
    public Result<CurrentUser> me(@Parameter(hidden = true) @RequestAttribute("currentUser") CurrentUser user) {
        return Result.ok(user);
    }
}
