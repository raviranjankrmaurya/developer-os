package com.raviranjan.os.dto.billing;

/** What the browser needs to continue a checkout. */
public class CheckoutDto {

    private final String providerRef;
    private final String redirectUrl;
    private final int amountCents;
    private final String currency;
    private final String provider;

    public CheckoutDto(String providerRef, String redirectUrl, int amountCents, String currency, String provider) {
        this.providerRef = providerRef;
        this.redirectUrl = redirectUrl;
        this.amountCents = amountCents;
        this.currency = currency;
        this.provider = provider;
    }

    public String getProviderRef() { return providerRef; }
    public String getRedirectUrl() { return redirectUrl; }
    public int getAmountCents() { return amountCents; }
    public String getCurrency() { return currency; }
    public String getProvider() { return provider; }
}
