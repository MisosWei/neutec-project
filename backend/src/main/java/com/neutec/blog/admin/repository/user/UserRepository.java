package com.neutec.blog.admin.repository.user;

import com.neutec.blog.admin.entity.user.User;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserRepository extends JpaRepository<User, Long> {

    /** 以 Email（不分大小寫）查詢未刪除的使用者。 */
    @Query("select u from User u where lower(u.email) = lower(:email) and u.deleted = false")
    Optional<User> findActiveByEmail(@Param("email") String email);
}
