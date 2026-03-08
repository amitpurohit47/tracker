package com.finance.tracker.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.hypersistence.utils.hibernate.type.json.JsonType;
import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.Type;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Entity
@JsonIgnoreProperties(ignoreUnknown = true)
@Table(name = "portfolio")
public class Portfolio {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "asset_id")
    private Integer assetId;

    @Column(name = "asset_name", nullable = false)
    private String assetName;

    @Column(name = "isin_code", length = 50)
    private String isinCode;

    @Column(name = "asset_class", nullable = false)
    private String assetClass;

    @Column(name = "invested_value", precision = 15, scale = 2)
    private BigDecimal investedValue = BigDecimal.ZERO;

    @Column(name = "current_value", precision = 15, scale = 2)
    private BigDecimal currentValue = BigDecimal.ZERO;

    @Column(name = "unit", length = 10)
    private String unit;

    @Column(name = "quantity", precision = 15, scale = 4)
    private BigDecimal quantity;

    @Column(name = "is_sip_active")
    private Boolean isSipActive = false;

    @Column(name = "sip_amount", precision = 15, scale = 2)
    private BigDecimal sipAmount;

    @Column(name = "sip_date")
    private Integer sipDate;

    @Column(name = "sip_recorded")
    private LocalDate sipRecorded;

    // --- The JSONB Mapping ---
    @Type(JsonType.class)
    @Column(name = "allocations", columnDefinition = "jsonb")
    private FundAllocation allocations;

    @UpdateTimestamp
    @Column(name = "last_updated")
    private LocalDateTime lastUpdated;

    @Column(name = "asset_start_date")
    private LocalDate assetStartDate;
}