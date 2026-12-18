package cn.campusmate.activity;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import java.util.List;
import org.apache.ibatis.annotations.*;

@Mapper
public interface ActivityMapper {
    record Category(long id, String name) {}

    @Select("SELECT id, name FROM activity_category ORDER BY sort_order, id")
    List<Category> categories();

    @Select("SELECT id FROM interest_tag")
    List<Long> tagIds();

    @Insert("""
        INSERT INTO activity(owner_id, category_id, title, description, cover_url, area, location,
            signup_deadline, starts_at, ends_at, capacity, join_mode)
        VALUES(#{owner}, #{d.categoryId}, #{d.title}, #{d.description}, #{d.coverUrl}, #{d.area},
            #{d.location}, #{d.signupDeadline}, #{d.startsAt}, #{d.endsAt}, #{d.capacity},
            COALESCE(#{d.joinMode}, 'REVIEW'))
        """)
    void insert(@Param("owner") long owner, @Param("d") ActivityDraft draft);

    @Select("SELECT LAST_INSERT_ID()")
    long insertedId();

    @Insert("INSERT INTO activity_tag(activity_id, tag_id) VALUES(#{id}, #{tag})")
    void addTag(@Param("id") long id, @Param("tag") long tag);

    String VIEW = """
        SELECT a.id, a.owner_id, p.nickname, a.title, a.description, a.cover_url, a.category_id,
               c.name AS category, a.area, a.location, a.signup_deadline, a.starts_at, a.ends_at,
               a.capacity, a.joined_count, a.join_mode,
               CASE WHEN a.ends_at <= UTC_TIMESTAMP() THEN 'ENDED'
                    WHEN a.starts_at <= UTC_TIMESTAMP() THEN 'ONGOING'
                    WHEN a.signup_deadline <= UTC_TIMESTAMP() THEN 'CLOSED'
                    WHEN a.joined_count >= a.capacity THEN 'FULL' ELSE 'OPEN' END AS state,
               ap.status AS my_status,
               (SELECT GROUP_CONCAT(t.name ORDER BY t.id) FROM activity_tag atg
                JOIN interest_tag t ON t.id = atg.tag_id WHERE atg.activity_id = a.id) AS tags,
               (SELECT COUNT(*) FROM activity_tag t JOIN user_tag u ON u.tag_id = t.tag_id
                WHERE t.activity_id = a.id AND u.user_id = #{uid}) AS common_tags
        FROM activity a JOIN activity_category c ON c.id = a.category_id
        JOIN user_profile p ON p.user_id = a.owner_id
        LEFT JOIN activity_application ap ON ap.activity_id = a.id AND ap.user_id = #{uid}
        WHERE a.status = 'PUBLISHED'
        """;

    @Select(VIEW + " AND a.id = #{id}")
    ActivityView detail(@Param("uid") long uid, @Param("id") long id);

    @Select(VIEW + """
        AND (#{categoryId} IS NULL OR a.category_id = #{categoryId})
        AND (#{area} = '' OR a.area = #{area})
        AND (#{keyword} = '' OR LOCATE(#{keyword}, a.title) > 0 OR LOCATE(#{keyword}, a.location) > 0)
        AND (#{scope} = 'all' OR (#{scope} = 'created' AND a.owner_id = #{uid})
             OR (#{scope} = 'applied' AND ap.user_id IS NOT NULL))
        ORDER BY (a.ends_at <= UTC_TIMESTAMP()), a.starts_at, a.id
        """)
    Page<ActivityView> search(Page<ActivityView> page, @Param("uid") long uid,
            @Param("keyword") String keyword, @Param("area") String area, @Param("categoryId") Long categoryId,
            @Param("scope") String scope);

    @Select(VIEW + """
        AND a.owner_id <> #{uid} AND a.signup_deadline > UTC_TIMESTAMP()
        AND a.joined_count < a.capacity AND (ap.status IS NULL OR ap.status IN ('WITHDRAWN','LEFT'))
        ORDER BY common_tags DESC, a.starts_at, a.id LIMIT 10
        """)
    List<ActivityView> recommendations(@Param("uid") long uid);
}
