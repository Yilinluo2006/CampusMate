package cn.campusmate.activity;

import cn.campusmate.auth.CurrentUser;
import cn.campusmate.common.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import java.util.List;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/activities")
@SecurityRequirement(name = "bearerAuth")
public class MembershipController {
    private final MembershipService service;

    public MembershipController(MembershipService service) {
        this.service = service;
    }

    @PostMapping("/{id}/applications")
    @Operation(summary = "申请加入，直接加入模式自动通过")
    public Result<String> apply(@PathVariable long id, @Parameter(hidden = true) @RequestAttribute("currentUser") CurrentUser user) {
        return Result.ok(service.apply(id, user.id()));
    }

    @GetMapping("/{id}/applications")
    @Operation(summary = "发起人查看申请列表")
    public Result<List<MembershipMapper.Applicant>> list(@PathVariable long id,
            @Parameter(hidden = true) @RequestAttribute("currentUser") CurrentUser user) {
        return Result.ok(service.applicants(id, user.id()));
    }

    @PutMapping("/{id}/applications/{uid}")
    @Operation(summary = "发起人审核申请，accept 为 true 表示同意")
    public Result<String> review(@PathVariable long id, @PathVariable long uid, @RequestParam boolean accept,
            @Parameter(hidden = true) @RequestAttribute("currentUser") CurrentUser user) {
        return Result.ok(service.review(id, user.id(), uid, accept));
    }

    @DeleteMapping("/{id}/applications/me")
    @Operation(summary = "撤回我的申请或退出未开始的活动")
    public Result<String> leave(@PathVariable long id, @Parameter(hidden = true) @RequestAttribute("currentUser") CurrentUser user) {
        return Result.ok(service.leave(id, user.id()));
    }
}
