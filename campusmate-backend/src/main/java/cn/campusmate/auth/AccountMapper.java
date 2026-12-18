package cn.campusmate.auth;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface AccountMapper extends BaseMapper<Account> {
    @Insert("INSERT INTO user_profile(user_id, nickname) VALUES(#{id}, #{nickname})")
    int addProfile(@Param("id") long id, @Param("nickname") String nickname);

    @Select("SELECT id, username, password_hash, role_code, enabled FROM sys_user WHERE username = #{name}")
    Account findByName(@Param("name") String name);
}
