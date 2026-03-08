package com.finance.tracker.data.processing;

import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

import static com.finance.tracker.utils.Sectors.TECHNOLOGY;

@Component
public class PortfolioNormalizer {

    private final Map<String, String> sectorMap;

    public PortfolioNormalizer() {
        sectorMap = new HashMap<>();
        buildSectorMap();
    }

    public String getCanonicalSector(String sector) {
        return sectorMap.getOrDefault(sector, "");
    }

    private void buildSectorMap() {
        this.sectorMap.put("it", TECHNOLOGY.sector());
        this.sectorMap.put("IT", TECHNOLOGY.sector());
        this.sectorMap.put("I.T.", TECHNOLOGY.sector());
        this.sectorMap.put("I.T", TECHNOLOGY.sector());
        this.sectorMap.put("technology", TECHNOLOGY.sector());
        this.sectorMap.put("Technology", TECHNOLOGY.sector());
        this.sectorMap.put("tech", TECHNOLOGY.sector());
        this.sectorMap.put("Tech", TECHNOLOGY.sector());
        this.sectorMap.put("Information Technology", TECHNOLOGY.sector());
        this.sectorMap.put("Information technology", TECHNOLOGY.sector());
        this.sectorMap.put("information technology", TECHNOLOGY.sector());
    }
}
