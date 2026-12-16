package com.raviranjan.os.dto.ai;

/** Quota and cost for the signed-in owner. */
public class AiUsageDto {

    private final int usedToday;
    private final int dailyLimit;
    private final long costMicros;
    private final boolean configured;

    public AiUsageDto(int usedToday, int dailyLimit, long costMicros, boolean configured) {
        this.usedToday = usedToday;
        this.dailyLimit = dailyLimit;
        this.costMicros = costMicros;
        this.configured = configured;
    }

    public int getUsedToday() { return usedToday; }
    public int getDailyLimit() { return dailyLimit; }
    public long getCostMicros() { return costMicros; }
    public boolean isConfigured() { return configured; }
}
