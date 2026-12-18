package cn.campusmate.admin;

import org.apache.ibatis.annotations.*;

@Mapper
public interface AdminMapper {
    record Stats(long users, long disabled, long recruiting, long removed) {}

    @Select("""
        SELECT (SELECT COUNT(*) FROM sys_user WHERE role_code='USER') AS users,
               (SELECT COUNT(*) FROM sys_user WHERE role_code='USER' AND enabled=0) AS disabled,
               (SELECT COUNT(*) FROM activity WHERE status='PUBLISHED'
                  AND signup_deadline > UTC_TIMESTAMP() AND joined_count < capacity) AS recruiting,
               (SELECT COUNT(*) FROM activity WHERE status='REMOVED') AS removed
        """)
    Stats stats();
}
