package com.finance.tracker.utils;

public enum Sectors {
    TECHNOLOGY("Technology"),
    FINANCIAL_SERVICES("Financial Services"),
    CONSUMER_CYCLICAL("Consumer Cyclical"),
    CONSUMER_DEFENSIVE("Consumer Defensive"),
    ENERGY("Energy"),
    HEALTHCARE("Healthcare"),
    COMMUNICATION_SERVICES("Communication Services"),
    REAL_ESTATE("Real Estate"),
    INDUSTRIALS("Industrials"),
    UTILITIES("Utilities"),
    BASIC_MATERIALS("Basic Materials");



    private final String sectorName;

    Sectors(String sectorName) {
        this.sectorName = sectorName;
    }

    public String sector() {
        return sectorName;
    }

}
