package cn.campusmate.admin;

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
}
