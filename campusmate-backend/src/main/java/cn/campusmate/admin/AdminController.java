package cn.campusmate.admin;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import cn.campusmate.common.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin")
@SecurityRequirement(name = "bearerAuth")
public class AdminController {
    private final AdminService service;

    public AdminController(AdminService service) {
        this.service = service;
    }

    @GetMapping("/stats")
    @Operation(summary = "账号与招募统计")
    public Result<AdminMapper.Stats> stats() {
        return Result.ok(service.stats());
    }

    @GetMapping("/users")
    @Operation(summary = "按用户名或昵称查询普通账号")
    public Result<Page<AdminMapper.UserRow>> users(@RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "") String keyword) {
        return Result.ok(service.users(page, keyword));
    }

    @PutMapping("/users/{id}/enabled")
    @Operation(summary = "启用或禁用普通账号")
    public Result<Void> setEnabled(@PathVariable long id, @RequestParam boolean enabled) {
        service.setEnabled(id, enabled);
        return Result.ok(null);
    }

    @GetMapping("/activities")
    @Operation(summary = "按招募标题或发起人昵称查询活动")
    public Result<Page<AdminMapper.ActivityRow>> activities(@RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "") String keyword) {
        return Result.ok(service.activities(page, keyword));
    }

    @PutMapping("/activities/{id}/visible")
    @Operation(summary = "下架或恢复活动，保留原报名记录")
    public Result<Void> setVisible(@PathVariable long id, @RequestParam boolean visible) {
        service.setVisible(id, visible);
        return Result.ok(null);
    }
}
