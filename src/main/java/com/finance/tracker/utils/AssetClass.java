package com.finance.tracker.utils;

public enum AssetClass {
    EQUITY("Equity"),
    CASH("Cash"),
    MUTUAL_FUND("Mutual Fund"),
    COMMODITY("Commodity"),
    DEBT("Debt"),
    GOLD("Gold"),
    OTHERS("Others");

    private final String assetClass;

    AssetClass(String assetClass) {
        this.assetClass = assetClass;
    }

    public String asset() {
        return this.assetClass;
    }

}
