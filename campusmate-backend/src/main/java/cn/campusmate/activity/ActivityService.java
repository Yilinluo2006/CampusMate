package cn.campusmate.activity;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import java.util.List;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ActivityService {
    private final ActivityMapper mapper;

    public ActivityService(ActivityMapper mapper) {
        this.mapper = mapper;
    }

    public List<ActivityMapper.Category> categories() {
        return mapper.categories();
    }

    @Transactional
    public long publish(long owner, ActivityDraft d) {
        if (d.signupDeadline().isAfter(d.startsAt()) || !d.startsAt().isBefore(d.endsAt())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "请检查报名截止、开始和结束时间");
        }
        Set<Long> tags = d.tagIds() == null ? Set.of() : d.tagIds();
        if (categories().stream().noneMatch(c -> c.id() == d.categoryId()) || !mapper.tagIds().containsAll(tags)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "分类或标签不存在");
        }
        mapper.insert(owner, d);
        long id = mapper.insertedId();
        for (long tag : tags) {
            mapper.addTag(id, tag);
        }
        return id;
    }

    public ActivityView detail(long uid, long id) {
        var activity = mapper.detail(uid, id);
        if (activity == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "活动不存在或已下架");
        }
        return activity;
    }

    public Page<ActivityView> search(long uid, String keyword, String area, Long categoryId, int page, int size, String scope) {
        if (!Set.of("all", "created", "applied").contains(scope)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "无效的活动范围");
        }
        if (page < 1 || size < 1 || size > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "页码从 1 开始，每页 1 至 100 条");
        }
        return mapper.search(new Page<>(page, size), uid, keyword.strip(), area.strip(), categoryId, scope);
    }

    public List<ActivityView> recommendations(long uid) {
        return mapper.recommendations(uid);
    }
}
