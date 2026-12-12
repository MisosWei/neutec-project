package com.neutec.blog.admin.mapper.user;

import com.neutec.blog.admin.dto.auth.LoginUserDto;
import com.neutec.blog.admin.entity.user.User;
import org.mapstruct.Mapper;

@Mapper
public interface IUserMapper {

    /**
     * 轉換為登入回應中的使用者資料。
     *
     * @param user 使用者
     * @return 登入回應中的使用者資料
     */
    LoginUserDto toLoginUser(User user);
}
