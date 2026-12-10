package ru.igornikitin.studynotes.domain.audit;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.MappedSuperclass;
import lombok.Getter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.SourceType;
import org.hibernate.annotations.UpdateTimestamp;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

/** Автор и время создания записи и её последнего изменения. Время задаёт база данных. */
@MappedSuperclass
@EntityListeners(AuditingEntityListener.class)
@Getter
public abstract class AuditedEntity {

    @CreatedBy
    @Column(name = "created_by", updatable = false, columnDefinition = "text")
    private String createdBy;

    @LastModifiedBy
    @Column(name = "modified_by", columnDefinition = "text")
    private String modifiedBy;

    @CreationTimestamp(source = SourceType.DB)
    @Column(name = "created_at", updatable = false)
    private Instant createdAt;

    @UpdateTimestamp(source = SourceType.DB)
    @Column(name = "modified_at")
    private Instant modifiedAt;
}
