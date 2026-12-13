package com.campus.mall.user;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

@TableName("sys_user")
public class Account {
    @TableId(type = IdType.AUTO)
    public Long id;
    public String email;
    public String passwordHash;
    public String role;
    public String status;
}
