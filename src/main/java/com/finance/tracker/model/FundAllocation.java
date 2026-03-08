package com.finance.tracker.model;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Data
public class FundAllocation implements Serializable {
    @Serial
    private static final long serialVersionUID = 1l;
    private List<Holding> holdingList;
}