package com.neutec.blog.admin.entity.tag;

import com.neutec.blog.admin.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 標籤，名稱不分大小寫且不可重複。 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "tags")
public class Tag extends BaseEntity {

    @Column(nullable = false, length = 50)
    private String name;
}
