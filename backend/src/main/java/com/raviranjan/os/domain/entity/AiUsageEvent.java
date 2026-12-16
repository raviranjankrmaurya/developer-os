package com.raviranjan.os.domain.entity;

import com.raviranjan.os.common.BaseEntity;
import jakarta.persistence.*;

import java.util.UUID;

/** One AI request, for quota enforcement and cost tracking. */
@Entity
@Table(name = "ai_usage_events",
        indexes = @Index(name = "ix_ai_usage_user", columnList = "user_id,created_at"))
public class AiUsageEvent extends BaseEntity {

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "feature", nullable = false, length = 40)
    private String feature;

    @Column(name = "model", length = 100)
    private String model;

    @Column(name = "input_chars", nullable = false)
    private int inputChars;

    @Column(name = "output_chars", nullable = false)
    private int outputChars;

    /** Cost in micro-units of the currency (1/1,000,000), so no floating point is involved. */
    @Column(name = "cost_micros", nullable = false)
    private long costMicros;

    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }

    public String getFeature() { return feature; }
    public void setFeature(String feature) { this.feature = feature; }

    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }

    public int getInputChars() { return inputChars; }
    public void setInputChars(int inputChars) { this.inputChars = inputChars; }

    public int getOutputChars() { return outputChars; }
    public void setOutputChars(int outputChars) { this.outputChars = outputChars; }

    public long getCostMicros() { return costMicros; }
    public void setCostMicros(long costMicros) { this.costMicros = costMicros; }
}
