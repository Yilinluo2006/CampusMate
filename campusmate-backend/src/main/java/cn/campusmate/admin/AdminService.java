package cn.campusmate.admin;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import org.springframework.stereotype.Service;

@Service
public class AdminService {
    private final AdminMapper mapper;

    public AdminService(AdminMapper mapper) {
        this.mapper = mapper;
    }

    public AdminMapper.Stats stats() {
        return mapper.stats();
    }

    private <T> Page<T> page(int number) {
        if (number < 1) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "页码从 1 开始");
        return new Page<>(number, 10);
    }

    public Page<AdminMapper.UserRow> users(int number, String keyword) {
        return mapper.users(page(number), keyword.strip());
    }

    public void setEnabled(long id, boolean enabled) {
        if (mapper.setEnabled(id, enabled) != 1) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "找不到可管理的普通账号");
        }
    }

    public Page<AdminMapper.ActivityRow> activities(int number, String keyword) {
        return mapper.activities(page(number), keyword.strip());
    }

    public void setVisible(long id, boolean visible) {
        String expected = visible ? "REMOVED" : "PUBLISHED";
        String target = visible ? "PUBLISHED" : "REMOVED";
        if (mapper.changeStatus(id, expected, target) != 1) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "活动不存在或状态已变化，请刷新列表");
        }
    }
}
