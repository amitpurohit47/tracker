package com.finance.tracker.model;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

import java.util.List;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class QueryAst {
    private String intent;

    @JsonAlias({"target_entity"})
    private String targetEntity;

    @JsonAlias({"compare_entity"})
    private String compareEntity;

    private Integer limit;

    private String ordering;

    private List<QueryFilters> filters;
}
