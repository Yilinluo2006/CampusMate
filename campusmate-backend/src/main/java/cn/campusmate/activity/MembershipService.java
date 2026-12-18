package cn.campusmate.activity;

import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.*;

@Service
@Transactional
public class MembershipService {
    private final MembershipMapper mapper;

    public MembershipService(MembershipMapper mapper) {
        this.mapper = mapper;
    }

    // 先锁活动，再读写申请与成员，避免并发审核超额。
    private MembershipMapper.Event lock(long id) {
        var event = mapper.lock(id);
        if (event == null) throw new ResponseStatusException(NOT_FOUND, "活动不存在或已下架");
        return event;
    }

    private void requireOwner(long id, long uid) {
        if (lock(id).ownerId() != uid) throw new ResponseStatusException(FORBIDDEN, "仅发起人可管理申请");
    }

    public String apply(long id, long uid) {
        var event = lock(id);
        if (event.ownerId() == uid) throw new ResponseStatusException(BAD_REQUEST, "不能加入自己发布的活动");
        String state = mapper.status(id, uid);
        if ("PENDING".equals(state) || "APPROVED".equals(state)) {
            throw new ResponseStatusException(CONFLICT, "请勿重复报名");
        }
        if (event.accepting() == 0) throw new ResponseStatusException(CONFLICT, "报名已截止或满员");
        mapper.apply(id, uid);
        return "DIRECT".equals(event.joinMode()) ? approve(id, uid) : "PENDING";
    }

    public List<MembershipMapper.Applicant> applicants(long id, long owner) {
        requireOwner(id, owner);
        return mapper.applicants(id);
    }

    public String review(long id, long owner, long uid, boolean accept) {
        requireOwner(id, owner);
        if (!"PENDING".equals(mapper.status(id, uid))) {
            throw new ResponseStatusException(CONFLICT, "没有待审核的申请");
        }
        if (accept) return approve(id, uid);
        mapper.change(id, uid, "REJECTED");
        return "REJECTED";
    }

    private String approve(long id, long uid) {
        if (mapper.reserve(id) != 1) throw new ResponseStatusException(CONFLICT, "报名已截止或满员");
        mapper.change(id, uid, "APPROVED");
        mapper.join(id, uid);
        return "APPROVED";
    }

    public String leave(long id, long uid) {
        var event = lock(id);
        String state = mapper.status(id, uid);
        if ("PENDING".equals(state)) {
            mapper.change(id, uid, "WITHDRAWN");
            return "WITHDRAWN";
        }
        if (!"APPROVED".equals(state) || event.beforeStart() == 0) {
            throw new ResponseStatusException(CONFLICT, "只有活动开始前的成员可以退出");
        }
        if (mapper.leave(id, uid) != 1 || mapper.release(id) != 1) {
            throw new ResponseStatusException(CONFLICT, "成员或名额状态异常");
        }
        mapper.change(id, uid, "LEFT");
        return "LEFT";
    }
}
