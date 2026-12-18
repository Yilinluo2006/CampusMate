package cn.campusmate.auth;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

@TableName("sys_user")
public class Account {
    @TableId(type = IdType.AUTO)
    Long id;
    String username;
    String passwordHash;
    String roleCode;
    Boolean enabled;
}
