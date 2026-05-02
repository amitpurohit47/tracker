package com.finance.tracker.model;

import com.fasterxml.jackson.annotation.JsonAlias;
import lombok.Data;

@Data
public class QueryFilters {

    @JsonAlias("logical_link")
    private String logicalLink;

    private String operator;

    @JsonAlias("asset_name")
    private String assetName;

    private String value;
}
