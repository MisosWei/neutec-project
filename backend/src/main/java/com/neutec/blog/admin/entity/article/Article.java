package com.neutec.blog.admin.entity.article;

import com.neutec.blog.admin.entity.BaseEntity;
import com.neutec.blog.admin.entity.tag.Tag;
import com.neutec.blog.admin.entity.user.User;
import com.neutec.blog.admin.enums.ArticleStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.util.HashSet;
import java.util.Set;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 文章。 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "articles")
public class Article extends BaseEntity {

    @Column(nullable = false, length = 100)
    private String title;

    @Column(nullable = false, columnDefinition = "text")
    private String content;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ArticleStatus status;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "author_id", nullable = false, updatable = false)
    private User author;

    /** 樂觀鎖版本號。 */
    @Version
    @Column(nullable = false)
    private Long version;

    @ManyToMany
    @JoinTable(
            name = "article_tags",
            joinColumns = @JoinColumn(name = "article_id"),
            inverseJoinColumns = @JoinColumn(name = "tag_id"))
    private Set<Tag> tags = new HashSet<>();

    /**
     * 以指定的標籤取代現有標籤。
     *
     * @param newTags 新的標籤
     */
    public void replaceTags(Set<Tag> newTags) {
        tags.retainAll(newTags);
        tags.addAll(newTags);
    }
}
