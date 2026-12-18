package cn.campusmate.profile;

import cn.campusmate.auth.CurrentUser;
import cn.campusmate.common.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users/me/profile")
@SecurityRequirement(name = "bearerAuth")
public class ProfileController {
    private final ProfileService service;

    public ProfileController(ProfileService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "查看我的资料")
    public Result<Profile> get(@Parameter(hidden = true) @RequestAttribute("currentUser") CurrentUser user) {
        return Result.ok(service.find(user.id()));
    }

    @PutMapping
    @Operation(summary = "保存我的资料")
    public Result<Profile> save(@Parameter(hidden = true) @RequestAttribute("currentUser") CurrentUser user,
                                @Valid @RequestBody Profile profile) {
        return Result.ok(service.save(user.id(), profile));
    }
}
