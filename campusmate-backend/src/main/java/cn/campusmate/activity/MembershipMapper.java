package cn.campusmate.activity;

import java.util.List;
import org.apache.ibatis.annotations.*;

@Mapper
public interface MembershipMapper {
    record Event(long ownerId, String joinMode, int accepting, int beforeStart) {}
    record Applicant(long userId, String nickname, String status) {}

    @Select("""
        SELECT owner_id, join_mode,
          (signup_deadline > UTC_TIMESTAMP() AND joined_count < capacity) AS accepting,
          (starts_at > UTC_TIMESTAMP()) AS before_start
        FROM activity WHERE id = #{id} AND status = 'PUBLISHED' FOR UPDATE
        """)
    Event lock(long id);

    @Select("SELECT status FROM activity_application WHERE activity_id=#{id} AND user_id=#{uid}")
    String status(@Param("id") long id, @Param("uid") long uid);

    @Select("""
        SELECT ap.user_id, p.nickname, ap.status FROM activity_application ap
        JOIN user_profile p ON p.user_id = ap.user_id
        WHERE ap.activity_id = #{id} ORDER BY ap.applied_at, ap.id
        """)
    List<Applicant> applicants(long id);

    @Insert("""
        INSERT INTO activity_application(activity_id,user_id) VALUES(#{id},#{uid})
        ON DUPLICATE KEY UPDATE status='PENDING', applied_at=UTC_TIMESTAMP()
        """)
    void apply(@Param("id") long id, @Param("uid") long uid);

    @Update("UPDATE activity_application SET status=#{state} WHERE activity_id=#{id} AND user_id=#{uid}")
    int change(@Param("id") long id, @Param("uid") long uid, @Param("state") String state);

    @Update("""
        UPDATE activity SET joined_count=joined_count+1
        WHERE id=#{id} AND joined_count < capacity AND signup_deadline > UTC_TIMESTAMP() AND status='PUBLISHED'
        """)
    int reserve(long id);

    @Insert("""
        INSERT INTO activity_member(activity_id,user_id) VALUES(#{id},#{uid})
        ON DUPLICATE KEY UPDATE left_at=NULL, joined_at=UTC_TIMESTAMP()
        """)
    void join(@Param("id") long id, @Param("uid") long uid);

    @Update("""
        UPDATE activity_member SET left_at=UTC_TIMESTAMP()
        WHERE activity_id=#{id} AND user_id=#{uid} AND left_at IS NULL
        """)
    int leave(@Param("id") long id, @Param("uid") long uid);

    @Update("UPDATE activity SET joined_count=joined_count-1 WHERE id=#{id} AND joined_count>0")
    int release(long id);
}
