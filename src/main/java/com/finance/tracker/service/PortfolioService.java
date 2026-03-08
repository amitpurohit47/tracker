package com.finance.tracker.service;
import com.finance.tracker.model.Portfolio;
import com.finance.tracker.repository.PortfolioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PortfolioService {

    private final PortfolioRepository portfolioRepository;

    public PortfolioService(PortfolioRepository portfolioRepository) {
        this.portfolioRepository = portfolioRepository;
    }

    public List<Portfolio> getAllAssets() {
        return portfolioRepository.findAll();
    }

    public Portfolio getAssetById(Integer id) {
        return portfolioRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Asset not found with ID: " + id));
    }

    @Transactional
    public Portfolio createAsset(Portfolio portfolio) {
        portfolio.setAssetId(null);
        portfolio.setLastUpdated(null);
        portfolio.setSipRecorded(null);
        return portfolioRepository.save(portfolio);
    }

    @Transactional
    public Portfolio updateAsset(Integer id, Portfolio updatedPortfolio) {
        Portfolio existing = getAssetById(id);

        existing.setAssetName(updatedPortfolio.getAssetName());
        existing.setAssetClass(updatedPortfolio.getAssetClass());
        existing.setIsSipActive(updatedPortfolio.getIsSipActive());
        existing.setSipAmount(updatedPortfolio.getSipAmount());
        existing.setSipDate(updatedPortfolio.getSipDate());
        existing.setInvestedValue(updatedPortfolio.getInvestedValue());
        existing.setCurrentValue(updatedPortfolio.getCurrentValue());
        existing.setQuantity(updatedPortfolio.getQuantity());
        existing.setUnit(updatedPortfolio.getUnit());
        existing.setAssetStartDate(updatedPortfolio.getAssetStartDate());

        return portfolioRepository.save(existing);
    }

    @Transactional
    public void deleteAsset(Integer id) {
        Portfolio existing = getAssetById(id);
        portfolioRepository.delete(existing);
    }
}