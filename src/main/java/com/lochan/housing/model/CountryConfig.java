package com.lochan.housing.model;

public record CountryConfig(
        String code,
        String name,
        String currency,
        String symbol,
        double fxScale,
        String distanceUnit,
        int chatFeeLocal,
        int listingFeeLocal,
        int proMonthlyLocal,
        String recommendedPaymentRail
) {}
