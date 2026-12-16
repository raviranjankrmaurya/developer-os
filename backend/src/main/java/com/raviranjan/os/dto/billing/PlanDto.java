package com.raviranjan.os.dto.billing;

import com.raviranjan.os.domain.entity.SubscriptionPlan;

public class PlanDto {

    private final String code;
    private final String name;
    private final String description;
    private final int priceCents;
    private final String interval;
    private final int periodDays;

    public PlanDto(SubscriptionPlan plan) {
        this.code = plan.getCode();
        this.name = plan.getName();
        this.description = plan.getDescription();
        this.priceCents = plan.getPriceCents();
        this.interval = plan.getInterval();
        this.periodDays = plan.getPeriodDays();
    }

    public String getCode() { return code; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public int getPriceCents() { return priceCents; }
    public String getInterval() { return interval; }
    public int getPeriodDays() { return periodDays; }
}
