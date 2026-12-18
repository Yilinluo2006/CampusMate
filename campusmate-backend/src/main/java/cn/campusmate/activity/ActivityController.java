package cn.campusmate.activity;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import cn.campusmate.auth.CurrentUser;
import cn.campusmate.common.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/activities")
@SecurityRequirement(name = "bearerAuth")
public class ActivityController {
    private final ActivityService service;

    public ActivityController(ActivityService service) {
        this.service = service;
    }

    @GetMapping("/categories")
    @Operation(summary = "搭子分类")
    public Result<List<ActivityMapper.Category>> categories() {
        return Result.ok(service.categories());
    }

    @PostMapping
    @Operation(summary = "发布招募，返回活动 ID")
    public Result<Long> publish(@Parameter(hidden = true) @RequestAttribute("currentUser") CurrentUser user,
                                @Valid @RequestBody ActivityDraft draft) {
        return Result.ok(service.publish(user.id(), draft));
    }

    @GetMapping("/{id}")
    @Operation(summary = "活动详情")
    public Result<ActivityView> detail(@Parameter(hidden = true) @RequestAttribute("currentUser") CurrentUser user, @PathVariable long id) {
        return Result.ok(service.detail(user.id(), id));
    }

    @GetMapping
    @Operation(summary = "搜索搭子广场")
    public Result<Page<ActivityView>> search(@Parameter(hidden = true) @RequestAttribute("currentUser") CurrentUser user,
            @RequestParam(defaultValue = "") String keyword, @RequestParam(defaultValue = "") String area,
            @RequestParam(required = false) Long categoryId, @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size, @RequestParam(defaultValue = "all") String scope) {
        return Result.ok(service.search(user.id(), keyword, area, categoryId, page, size, scope));
    }

    @GetMapping("/recommendations")
    @Operation(summary = "按共同兴趣数和开始时间推荐最多十个可报名活动")
    public Result<List<ActivityView>> recommendations(@Parameter(hidden = true) @RequestAttribute("currentUser") CurrentUser user) {
        return Result.ok(service.recommendations(user.id()));
    }
}
