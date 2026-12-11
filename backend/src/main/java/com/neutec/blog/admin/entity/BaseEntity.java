package com.neutec.blog.admin.entity;

import jakarta.persistence.Column;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import java.time.Instant;
import lombok.Getter;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

/**
 * 所有 Entity 共用的主鍵與稽核欄位。
 *
 * <p>稽核欄位由 Spring Data JPA Auditing 自動填寫。
 */
@Getter
@MappedSuperclass
@EntityListeners(AuditingEntityListener.class)
public abstract class BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @CreatedBy
    @Column(name = "create_user", nullable = false, updatable = false)
    private Long createUser;

    @CreatedDate
    @Column(name = "create_datetime", nullable = false, updatable = false)
    private Instant createDatetime;

    @LastModifiedBy
    @Column(name = "update_user", nullable = false)
    private Long updateUser;

    @LastModifiedDate
    @Column(name = "update_datetime", nullable = false)
    private Instant updateDatetime;
}
