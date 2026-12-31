package com.lochan.housing.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Runs once a day (03:00 server time) to refresh area average prices
 * from licensed MLS / partner real estate feeds once API keys are approved.
 */
@Component
public class DailyPriceScheduler {

    private static final Logger log = LoggerFactory.getLogger(DailyPriceScheduler.class);

    @Scheduled(cron = "0 0 3 * * *")
    public void refreshAreaAveragePrices() {
        log.info("DailyPriceScheduler: ready to sync licensed housing partner feeds (MLS / Zillow Partner / MagicBricks Partner).");
    }
}
