package cn.campusmate.admin;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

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

    record UserRow(long id, String username, String nickname, boolean enabled) {}

    @Select("""
        SELECT u.id, u.username, p.nickname, u.enabled
        FROM sys_user u JOIN user_profile p ON p.user_id=u.id
        WHERE u.role_code='USER' AND (#{q}='' OR LOCATE(#{q},u.username)>0 OR LOCATE(#{q},p.nickname)>0)
        ORDER BY u.id DESC
        """)
    Page<UserRow> users(Page<UserRow> page, @Param("q") String keyword);

    @Update("UPDATE sys_user SET enabled=#{enabled} WHERE id=#{id} AND role_code='USER'")
    int setEnabled(@Param("id") long id, @Param("enabled") boolean enabled);

    record ActivityRow(long id, String title, String nickname, String location, String status,
                       int joinedCount, int capacity, String description) {}

    @Select("""
        SELECT a.id, a.title, p.nickname, a.location, a.status, a.joined_count, a.capacity, a.description
        FROM activity a JOIN user_profile p ON p.user_id=a.owner_id
        WHERE #{q}='' OR LOCATE(#{q},a.title)>0 OR LOCATE(#{q},p.nickname)>0
        ORDER BY a.id DESC
        """)
    Page<ActivityRow> activities(Page<ActivityRow> page, @Param("q") String keyword);

    @Update("""
        UPDATE activity SET status=#{target}
        WHERE id=#{id} AND status=#{expected}
        """)
    int changeStatus(@Param("id") long id, @Param("expected") String expected, @Param("target") String target);
}
