package com.neutec.blog.admin.repository.user;

import static org.assertj.core.api.Assertions.assertThat;

import com.neutec.blog.admin.app.BlogAdminApplication;
import com.neutec.blog.admin.config.JpaConfig;
import com.neutec.blog.admin.entity.user.User;
import com.neutec.blog.admin.security.SecurityAuditorAware;
import com.neutec.blog.admin.support.TestcontainersConfig;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;

@DataJpaTest
@ContextConfiguration(classes = BlogAdminApplication.class)
@Import({JpaConfig.class, SecurityAuditorAware.class, TestcontainersConfig.class})
@ActiveProfiles("test")
class UserRepositoryTest {

    @Autowired
    private IUserRepository userRepository;

    @Test
    void save_fillsIdAndAuditColumns() {
        User saved = userRepository.saveAndFlush(user("a@example.com", false));

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getCreateUser()).isEqualTo(SecurityAuditorAware.SYSTEM_USER_ID);
        assertThat(saved.getUpdateUser()).isEqualTo(SecurityAuditorAware.SYSTEM_USER_ID);
        assertThat(saved.getCreateDatetime()).isNotNull();
        assertThat(saved.getUpdateDatetime()).isNotNull();
    }

    @Test
    void findActiveByEmail_ignoresCase() {
        User saved = userRepository.saveAndFlush(user("Mixed@example.com", false));

        assertThat(userRepository.findActiveByEmail("mIXED@EXAMPLE.com"))
                .get()
                .extracting(User::getId)
                .isEqualTo(saved.getId());
    }

    @Test
    void findActiveByEmail_excludesDeletedUser_andEmailCanBeReused() {
        userRepository.saveAndFlush(user("reuse@example.com", true));
        assertThat(userRepository.findActiveByEmail("reuse@example.com")).isEmpty();

        User active = userRepository.saveAndFlush(user("reuse@example.com", false));
        assertThat(userRepository.findActiveByEmail("reuse@example.com"))
                .get()
                .extracting(User::getId)
                .isEqualTo(active.getId());
    }

    private static User user(String email, boolean deleted) {
        User user = new User();
        user.setEmail(email);
        user.setPasswordHash("hash");
        user.setDisplayName("User");
        if (deleted) {
            user.setDeleted(true);
            user.setDeleteUser(SecurityAuditorAware.SYSTEM_USER_ID);
            user.setDeleteDatetime(Instant.now());
        }
        return user;
    }
}
