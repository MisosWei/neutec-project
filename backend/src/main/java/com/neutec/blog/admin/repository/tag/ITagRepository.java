package com.neutec.blog.admin.repository.tag;

import com.neutec.blog.admin.entity.tag.Tag;
import java.util.Collection;
import java.util.Set;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ITagRepository extends JpaRepository<Tag, Long>, JpaSpecificationExecutor<Tag> {

    /**
     * 依名稱一次查詢多個標籤。
     *
     * @param lowerNames 小寫的標籤名稱
     * @return 已存在的標籤
     */
    @Query("select t from Tag t where lower(t.name) in :lowerNames")
    Set<Tag> findByLowerNames(@Param("lowerNames") Collection<String> lowerNames);

    /**
     * 新增標籤；名稱已存在時（不分大小寫）不做任何事。
     *
     * @param name 標籤名稱
     * @param userId 建立者的使用者 ID
     */
    @Modifying
    @Query(
            nativeQuery = true,
            value =
                    """
                    INSERT INTO tags (name, create_user, update_user)
                    VALUES (:name, :userId, :userId)
                    ON CONFLICT DO NOTHING
                    """)
    void insertIfAbsent(@Param("name") String name, @Param("userId") long userId);
}
