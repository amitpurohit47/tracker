package com.finance.tracker.model;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

@Data
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class Holding implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @JsonAlias("asset_name")
    private String assetName;
    private BigDecimal weighting;
    private String ticker;
    private String sector;
    private String sectorCode;
    private String holdingType;
    private String isin;
}
