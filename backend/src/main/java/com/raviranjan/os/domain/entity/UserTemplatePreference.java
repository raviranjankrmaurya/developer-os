package com.raviranjan.os.domain.entity;

import com.raviranjan.os.common.BaseEntity;
import jakarta.persistence.*;

import java.util.UUID;

/** The template an owner has chosen. One row per user. */
@Entity
@Table(name = "user_template_preferences",
        uniqueConstraints = @UniqueConstraint(name = "ux_utp_user", columnNames = "user_id"))
public class UserTemplatePreference extends BaseEntity {

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "template_id", nullable = false)
    private UUID templateId;

    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }

    public UUID getTemplateId() { return templateId; }
    public void setTemplateId(UUID templateId) { this.templateId = templateId; }
}
