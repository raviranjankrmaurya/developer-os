package com.raviranjan.os.domain.entity;

import com.raviranjan.os.common.BaseEntity;
import com.raviranjan.os.domain.enums.TransactionKind;
import com.raviranjan.os.domain.enums.TransactionStatus;
import jakarta.persistence.*;

import java.util.UUID;

/**
 * A payment attempt. {@code providerRef} is unique, which is what makes webhook handling
 * idempotent: the second delivery of the same event cannot create a second entitlement.
 */
@Entity
@Table(name = "transactions",
        uniqueConstraints = @UniqueConstraint(name = "ux_tx_provider_ref", columnNames = "provider_ref"),
        indexes = @Index(name = "ix_tx_user", columnList = "user_id"))
public class Transaction extends BaseEntity {

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Enumerated(EnumType.STRING)
    @Column(name = "kind", nullable = false, length = 30)
    private TransactionKind kind;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private TransactionStatus status = TransactionStatus.PENDING;

    @Column(name = "provider", nullable = false, length = 40)
    private String provider;

    @Column(name = "provider_ref", nullable = false, length = 120)
    private String providerRef;

    @Column(name = "amount_cents", nullable = false)
    private int amountCents;

    @Column(nullable = false, length = 3)
    private String currency = "INR";

    @Column(name = "template_slug", length = 60)
    private String templateSlug;

    @Column(name = "plan_code", length = 60)
    private String planCode;

    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }

    public TransactionKind getKind() { return kind; }
    public void setKind(TransactionKind kind) { this.kind = kind; }

    public TransactionStatus getStatus() { return status; }
    public void setStatus(TransactionStatus status) { this.status = status; }

    public String getProvider() { return provider; }
    public void setProvider(String provider) { this.provider = provider; }

    public String getProviderRef() { return providerRef; }
    public void setProviderRef(String providerRef) { this.providerRef = providerRef; }

    public int getAmountCents() { return amountCents; }
    public void setAmountCents(int amountCents) { this.amountCents = amountCents; }

    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }

    public String getTemplateSlug() { return templateSlug; }
    public void setTemplateSlug(String templateSlug) { this.templateSlug = templateSlug; }

    public String getPlanCode() { return planCode; }
    public void setPlanCode(String planCode) { this.planCode = planCode; }
}
