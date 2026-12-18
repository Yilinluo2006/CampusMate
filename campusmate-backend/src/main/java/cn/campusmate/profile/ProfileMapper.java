package cn.campusmate.profile;

import java.util.List;

import org.apache.ibatis.annotations.*;

@Mapper
public interface ProfileMapper {
    @Select("SELECT nickname, avatar_url, bio, preferred_area FROM user_profile WHERE user_id = #{id}")
    Profile find(long id);

    @Update("""
        UPDATE user_profile SET nickname = #{p.nickname}, avatar_url = #{p.avatarUrl},
            bio = #{p.bio}, preferred_area = #{p.preferredArea}
        WHERE user_id = #{id}
        """)
    void update(@Param("id") long id, @Param("p") Profile profile);

    @Select("""
        SELECT t.id, t.name, (u.user_id IS NOT NULL) AS chosen
        FROM interest_tag t LEFT JOIN user_tag u ON u.tag_id = t.id AND u.user_id = #{id}
        ORDER BY t.id
        """)
    List<Interest> interests(long id);

    @Select("SELECT user_id FROM user_profile WHERE user_id = #{id} FOR UPDATE")
    long lockProfile(long id);

    @Delete("DELETE FROM user_tag WHERE user_id = #{id}")
    void clearTags(long id);

    @Insert("INSERT INTO user_tag(user_id, tag_id) VALUES(#{id}, #{tag})")
    void addTag(@Param("id") long id, @Param("tag") long tag);

    @Select("""
        SELECT day_of_week, start_minute, end_minute FROM user_availability
        WHERE user_id = #{id} ORDER BY day_of_week, start_minute
        """)
    List<TimeSlot> availability(long id);

    @Delete("DELETE FROM user_availability WHERE user_id = #{id}")
    void clearSlots(long id);

    @Insert("""
        INSERT INTO user_availability(user_id, day_of_week, start_minute, end_minute)
        VALUES(#{id}, #{s.dayOfWeek}, #{s.startMinute}, #{s.endMinute})
        """)
    void addSlot(@Param("id") long id, @Param("s") TimeSlot slot);
}
