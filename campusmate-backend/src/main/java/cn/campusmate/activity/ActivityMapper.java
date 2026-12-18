package cn.campusmate.activity;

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
}
