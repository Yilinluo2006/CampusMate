package cn.campusmate.profile;

import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.Set;
import jakarta.validation.constraints.NotNull;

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

    public record Tags(@NotNull Set<@NotNull Long> tagIds) {}

    @GetMapping("/interests")
    @Operation(summary = "查看兴趣列表及我的选择")
    public Result<List<Interest>> interests(@Parameter(hidden = true) @RequestAttribute("currentUser") CurrentUser user) {
        return Result.ok(service.interests(user.id()));
    }

    @PutMapping("/interests")
    @Operation(summary = "保存我的兴趣，空数组清空选择")
    public Result<List<Interest>> saveTags(@Parameter(hidden = true) @RequestAttribute("currentUser") CurrentUser user,
                                           @Valid @RequestBody Tags input) {
        return Result.ok(service.saveTags(user.id(), input.tagIds()));
    }

    public record Schedule(@NotNull @Size(max = 100) List<@Valid @NotNull TimeSlot> slots) {}

    @GetMapping("/availability")
    @Operation(summary = "查看每周空闲时段")
    public Result<List<TimeSlot>> availability(@Parameter(hidden = true) @RequestAttribute("currentUser") CurrentUser user) {
        return Result.ok(service.availability(user.id()));
    }

    @PutMapping("/availability")
    @Operation(summary = "保存每周空闲时段，空数组清空")
    public Result<List<TimeSlot>> saveSlots(@Parameter(hidden = true) @RequestAttribute("currentUser") CurrentUser user,
                                            @Valid @RequestBody Schedule input) {
        return Result.ok(service.saveSlots(user.id(), input.slots()));
    }
}
