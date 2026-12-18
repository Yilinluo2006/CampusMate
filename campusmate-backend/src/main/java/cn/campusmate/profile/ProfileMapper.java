package cn.campusmate.profile;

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
}
