package com.finance.tracker.controller;

import com.finance.tracker.model.Portfolio;
import com.finance.tracker.service.PortfolioService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@CrossOrigin("*")
@RequestMapping("/api/portfolio")
public class PortfolioController {

    private final PortfolioService portfolioService;

    public PortfolioController(PortfolioService portfolioService) {
        this.portfolioService = portfolioService;
    }

    @GetMapping
    public ResponseEntity<List<Portfolio>> getAllAssets() {
        return ResponseEntity.ok(portfolioService.getAllAssets());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Portfolio> getAssetById(@PathVariable Integer id) {
        return ResponseEntity.ok(portfolioService.getAssetById(id));
    }

    @PostMapping
    public ResponseEntity<Portfolio> createAsset(@RequestBody Portfolio portfolio) {
        Portfolio created = portfolioService.createAsset(portfolio);
        return new ResponseEntity<>(created, HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Portfolio> updateAsset(@PathVariable Integer id, @RequestBody Portfolio portfolio) {
        return ResponseEntity.ok(portfolioService.updateAsset(id, portfolio));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteAsset(@PathVariable Integer id) {
        portfolioService.deleteAsset(id);
        return ResponseEntity.noContent().build();
    }
}