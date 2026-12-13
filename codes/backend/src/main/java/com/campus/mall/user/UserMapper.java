package com.campus.mall.user;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apache.ibatis.annotations.*;

@Mapper
public interface UserMapper extends BaseMapper<Account> {
    String USER_SQL = """
            SELECT CAST(u.id AS CHAR) AS id, u.email, u.role, u.status, p.nickname, p.phone
            FROM sys_user u JOIN user_profile p ON p.user_id=u.id
            """;

    @Select(USER_SQL + " WHERE u.id=#{id}")
    User findUser(long id);

    @Select(USER_SQL + " WHERE u.id=#{id} FOR UPDATE")
    User lockUser(long id);

    @Select("SELECT EXISTS(SELECT 1 FROM sys_user WHERE role='ADMIN')")
    boolean hasAdmin();

    @Select("<script>" + USER_SQL + """
            WHERE u.role='USER'
            <if test="keyword != ''">
              AND (LOCATE(LOWER(#{keyword}),u.email)>0 OR LOCATE(#{keyword},p.nickname)>0)
            </if>
            <if test="status != null"> AND u.status=#{status} </if>
            ORDER BY u.id DESC
            </script>
            """)
    Page<User> listUsers(Page<User> page, String keyword, UserService.Status status);

    @Update("UPDATE user_profile SET nickname=#{nickname},phone=#{phone} WHERE user_id=#{id}")
    void updateProfile(long id, String nickname, String phone);

    @Update("UPDATE sys_user SET status=#{status} WHERE id=#{id}")
    void updateStatus(long id, String status);

    @Select("SELECT id,email,password_hash,role,status FROM sys_user WHERE email=#{email}")
    Account findAccount(String email);

    @Insert("INSERT INTO user_profile(user_id,nickname) VALUES(#{userId},#{nickname})")
    void addProfile(long userId, String nickname);
}
