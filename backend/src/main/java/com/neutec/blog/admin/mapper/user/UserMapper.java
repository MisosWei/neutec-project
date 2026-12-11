package com.neutec.blog.admin.mapper.user;

import com.neutec.blog.admin.dto.auth.LoginUser;
import com.neutec.blog.admin.entity.user.User;
import org.mapstruct.Mapper;

@Mapper
public interface UserMapper {

    LoginUser toLoginUser(User user);
}
