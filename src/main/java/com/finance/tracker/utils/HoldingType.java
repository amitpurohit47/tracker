package com.finance.tracker.utils;

public enum HoldingType {
    EQUITY("Equity"),
    DEBT("Debt"),
    CASH("Cash"),
    BOND("Bond"),
    GOLD("Gold");

    private final String holdingType;

    HoldingType(String holdingType) {
        this.holdingType = holdingType;
    }

    public String type() {
        return holdingType;
    }
}
