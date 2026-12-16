package com.raviranjan.os.domain.entity;

import com.raviranjan.os.common.BaseEntity;
import jakarta.persistence.*;

import java.util.UUID;

/** A one-time template purchase. Permanent by definition — there is no expiry column. */
@Entity
@Table(name = "template_purchases",
        uniqueConstraints = @UniqueConstraint(name = "ux_purchase_user_template",
                columnNames = {"user_id", "template_id"}))
public class TemplatePurchase extends BaseEntity {

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "template_id", nullable = false)
    private UUID templateId;

    @Column(name = "transaction_id", nullable = false)
    private UUID transactionId;

    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }

    public UUID getTemplateId() { return templateId; }
    public void setTemplateId(UUID templateId) { this.templateId = templateId; }

    public UUID getTransactionId() { return transactionId; }
    public void setTransactionId(UUID transactionId) { this.transactionId = transactionId; }
}
