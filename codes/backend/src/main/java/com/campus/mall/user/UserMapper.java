package com.campus.mall.user;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apache.ibatis.annotations.*;

@Mapper
public interface UserMapper extends BaseMapper<Account> {
    User findUser(long id);

User lockUser(long id);

boolean hasAdmin();

Page<User> listUsers(Page<User> page, String keyword, UserService.Status status);

void updateProfile(long id, String nickname, String phone);

void updateStatus(long id, String status);

Account findAccount(String email);

void addProfile(long userId, String nickname);
}
