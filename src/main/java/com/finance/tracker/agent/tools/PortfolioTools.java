package com.finance.tracker.agent.tools;

import com.finance.tracker.data.processing.PortfolioNormalizer;
import com.finance.tracker.utils.AssetClass;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;

import static com.finance.tracker.sql.ToolsSql.*;
import static com.finance.tracker.utils.AssetClass.COMMODITY;
import static com.finance.tracker.utils.AssetClass.MUTUAL_FUND;
import static com.finance.tracker.utils.HoldingType.*;
import static com.finance.tracker.utils.Sectors.*;

@Slf4j
@Component
@RequiredArgsConstructor
public class PortfolioTools {

    private final JdbcTemplate jdbcTemplate;
    private final PortfolioNormalizer normalizer;

    // ==========================================
    // DIMENSION 1: OVERALL PERFORMANCE (P&L)
    // ==========================================
    @Tool("Calculates the net worth, total invested value, current value, absolute profit/loss, and overall percentage return of the entire portfolio.")
    public String getPortfolioPerformanceSummary() {
        System.out.println("--> [TOOL] Triggered: getPortfolioPerformanceSummary");


        try {
            Map<String, Object> result = jdbcTemplate.queryForMap(OVERALL_PERFORMANCE);
            BigDecimal invested = new BigDecimal(result.getOrDefault("total_invested", "0").toString());
            BigDecimal current = new BigDecimal(result.getOrDefault("total_current", "0").toString());

            if (invested.compareTo(BigDecimal.ZERO) == 0) return "The portfolio is currently empty.";

            BigDecimal absoluteReturn = current.subtract(invested);
            BigDecimal percentReturn = absoluteReturn.divide(invested, 4, RoundingMode.HALF_UP)
                    .multiply(new BigDecimal("100"));

            return String.format(
                    "Overall Portfolio Summary:\nTotal Invested: ₹%s\nCurrent Value: ₹%s\nAbsolute P&L: ₹%s\nOverall Return: %s%%",
                    invested.setScale(2, RoundingMode.HALF_UP),
                    current.setScale(2, RoundingMode.HALF_UP),
                    absoluteReturn.setScale(2, RoundingMode.HALF_UP),
                    percentReturn.setScale(2, RoundingMode.HALF_UP)
            );
        } catch (Exception e) {
            return "Database error while calculating portfolio performance.";
        }
    }


    // ==========================================
    // DIMENSION 3: CASHFLOW & SIP ANALYSIS
    // ==========================================
    @Tool("Analyzes active SIPs (Systematic Investment Plans) to calculate the total monthly cash outflow and lists active commitments.")
    public String getActiveSipCommitments() {
        System.out.println("--> [TOOL] Triggered: getActiveSipCommitments");


        try {
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(SIP_CASHFLOW);
            if (rows.isEmpty()) return "There are currently no active SIPs in the portfolio.";

            BigDecimal totalSip = BigDecimal.ZERO;
            StringBuilder sb = new StringBuilder("Active SIP Commitments:\n");

            for (Map<String, Object> row : rows) {
                String name = (String) row.get("asset_name");
                BigDecimal amt = new BigDecimal(row.get("sip_amount").toString());
                Integer date = (Integer) row.get("sip_date");
                totalSip = totalSip.add(amt);

                sb.append("- ").append(name).append(": ₹").append(amt).append(" (Deduction Date: ").append(date).append(")\n");
            }
            sb.append("\nTotal Monthly SIP Outflow: ₹").append(totalSip);
            return sb.toString();
        } catch (Exception e) {
            return "Database error while analyzing SIPs.";
        }
    }



    @Tool("""
        CRITICAL TOOL: Calculates total financial exposure to a specific asset, company, sector or how much cash user has
        Trigger this tool ANYTIME the user asks about their exposure, allocation, holdings, investments in a category or when user asks how much liquidity or cash he has.
        
        EXTRACTION RULES FOR LLM:
        - Extract ONLY the core target noun. 
        - DO NOT include words like "exposure", "sector", "my", or "the".
        - RULE FOR FUNDS: If the user asks for an underlying asset like "Debt funds" or "Index funds", extract ONLY the asset (e.g., "Debt", "Index").
        - RULE FOR MUTUAL FUNDS: If the user explicitly asks for "Mutual funds", extract the exact phrase "Mutual Fund".
        - Example 1: User says "How much am I invested in HDFC Bank?" -> You pass "HDFC Bank".
        - Example 2: User says "What is my exposure to tech?" -> You pass "tech".
        - Example 3: User says "Do I own any gold?" -> You pass "gold".
        
        CRITICAL SCHEMA RULE:
        You MUST pass the extracted value using the exact parameter key named 'category'. Do not use 'type', 'query', or any other key.
        
        Return the exact numerical breakdown provided by this tool to the user.
        """)
    public String getComprehensiveExposure(
            @P("The specific asset, class, or company to check") String category) {

        System.out.println("--> [TOOL] Triggered: getComprehensiveExposure | Raw Query: " + category);

        // 1. Clean the search term to ensure database hits
        String searchTerm = normalizeSearchTerm(category);
        String sqlParam = "%" + searchTerm + "%";

        log.info("Search term is {}", searchTerm);

        // 2. Direct Exposure: Search both asset_name (for stocks) AND asset_class (for gold/bonds)
        String macroSql = """
            SELECT COALESCE(SUM(current_value), 0) 
            FROM portfolio 
            WHERE asset_class ILIKE ? OR asset_name ILIKE ?
            """;
        BigDecimal macroExposure = BigDecimal.ZERO;
        try {
            // Pass sqlParam twice, once for asset_class, once for asset_name
            macroExposure = jdbcTemplate.queryForObject(macroSql, BigDecimal.class, sqlParam, sqlParam);
        } catch (Exception e) {
            System.err.println("Macro query failed: " + e.getMessage());
        }

        // 3. Nested Exposure: Search holdingType AND asset_name AND sector inside the JSONB
        String microSql = """
            SELECT COALESCE(SUM(p.current_value * (CAST(holding->>'weighting' AS NUMERIC) / 100)), 0)
            FROM portfolio p, jsonb_array_elements(p.allocations->'holdingList') AS holding
            WHERE holding->>'holdingType' ILIKE ? 
               OR holding->>'asset_name' ILIKE ?
               OR holding->>'sector' ILIKE ?
            """;
        BigDecimal microExposure = BigDecimal.ZERO;
        try {
            // Pass sqlParam three times for the three JSONB keys
            microExposure = jdbcTemplate.queryForObject(microSql, BigDecimal.class, sqlParam, sqlParam, sqlParam);
        } catch (Exception e) {
            System.err.println("Micro query failed: " + e.getMessage());
        }

        // 4. Handle edge case: Zero exposure everywhere
        if (macroExposure.compareTo(BigDecimal.ZERO) == 0 && microExposure.compareTo(BigDecimal.ZERO) == 0) {
            return String.format("You have ₹0 total exposure to '%s' in your portfolio.", category);
        }

        // 5. Build the strict response
        BigDecimal totalExposure = macroExposure.add(microExposure);

        return String.format(
                "Exposure Report for '%s':\n" +
                        "- Direct Portfolio Holdings: ₹%s\n" +
                        "- Indirect Nested Holdings (via Mutual Funds): ₹%s\n" +
                        "- Total Combined Exposure: ₹%s\n" +
                        "Instruct the user on these exact numbers.",
                category,
                macroExposure.setScale(2, RoundingMode.HALF_UP),
                microExposure.setScale(2, RoundingMode.HALF_UP),
                totalExposure.setScale(2, RoundingMode.HALF_UP)
        );
    }

    @Tool("""
        CRITICAL TOOL: Finds the best or worst performing assets in the portfolio based on percentage returns.
        Trigger this tool ANYTIME the user asks "What are my best investments?", "What is dragging my portfolio down?", "Top gainers", or "Top losers".
        
        EXTRACTION RULES FOR LLM:
        - You must determine if the user wants the best performers or worst performers.
        - If they ask for "best", "top", "gainers", or "most profitable", pass the exact string "gainers".
        - If they ask for "worst", "bottom", "losers", "bleeding", or "negative", pass the exact string "losers".
        
        CRITICAL SCHEMA RULE: 
        You MUST pass the extracted string using the exact parameter key named 'performanceType'.
        """)
    public String getBestAndWorstPerformers(
            @P("Must be exactly 'gainers' or 'losers'") String performanceType) {

        System.out.println("--> [TOOL] Triggered: getBestAndWorstPerformers | Type: " + performanceType);

        boolean isGainers = "gainers".equalsIgnoreCase(performanceType);
        String orderDirection = isGainers ? "DESC" : "ASC";

        // Calculates absolute and percentage profit for direct portfolio items
        String sql = String.format("""
            SELECT asset_name, invested_value, current_value,
                   (current_value - invested_value) as absolute_profit,
                   ((current_value - invested_value) / NULLIF(invested_value, 0)) * 100 as profit_percentage
            FROM portfolio
            WHERE invested_value > 0
            ORDER BY profit_percentage %s
            LIMIT 5
            """, orderDirection);

        try {
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql);
            if (rows.isEmpty()) return "Not enough data to calculate performance.";

            String title = isGainers ? "Top 5 Performing Assets (Gainers):" : "Bottom 5 Performing Assets (Losers):";
            StringBuilder sb = new StringBuilder(title + "\n");

            for (int i = 0; i < rows.size(); i++) {
                String name = (String) rows.get(i).get("asset_name");
                BigDecimal absoluteProfit = new BigDecimal(rows.get(i).get("absolute_profit").toString());
                BigDecimal percentage = new BigDecimal(rows.get(i).get("profit_percentage").toString());

                String sign = absoluteProfit.compareTo(BigDecimal.ZERO) >= 0 ? "+" : "";
                sb.append(i + 1).append(". ").append(name)
                        .append(" -> P&L: ").append(sign).append("₹").append(absoluteProfit.setScale(2, RoundingMode.HALF_UP))
                        .append(" (").append(sign).append(percentage.setScale(2, RoundingMode.HALF_UP)).append("%)\n");
            }
            return sb.toString();
        } catch (Exception e) {
            return "Database error while calculating performance metrics.";
        }
    }

    @Tool("""
        CRITICAL TOOL: Lists the user's top highest-value individual stocks or assets across their entire portfolio.
        Trigger this anytime the user asks "What are my top stocks?", "What are my biggest holdings?", or "Show my top 5 investments".
        
        EXTRACTION RULES FOR LLM:
        - Extract ONLY the numerical limit the user is asking for.
        - If the user says "top 5", pass the integer 5.
        - If the user says "top 10", pass the integer 10.
        - If the user doesn't specify a number (e.g., "What are my top holdings?"), pass the integer 5 as a default.
        
        CRITICAL SCHEMA RULE: 
        You MUST pass the extracted integer using the exact parameter key named 'limit'.
        """)
    public String getTopHoldings(
            @P("The number of top assets to retrieve (default is 5).") int limit) {

        System.out.println("--> [TOOL] Triggered: getTopHoldings | Limit: " + limit);
        if (limit <= 0 || limit > 50) limit = 5; // Sanity check

        // UNION ALL merges direct equity and nested JSONB holdings into one virtual table
        String sql = """
                WITH CombinedHoldings AS (
                        -- 1. Direct Equity Portfolio Holdings
                        SELECT TRIM(asset_name) as asset_name,
                               CAST(COALESCE(current_value, 0) AS NUMERIC) as val
                        FROM portfolio
                        WHERE asset_class ILIKE '%Equity%'
                    
                        UNION ALL
                    
                        -- 2. Nested Equity Holdings (Safely extracted from Mutual Funds)
                        SELECT TRIM(holding->>'securityName') as asset_name,
                               CAST((COALESCE(p.current_value, 0) * (CAST(NULLIF(TRIM(holding->>'weighting'), '') AS NUMERIC) / 100)) AS NUMERIC) as val
                        FROM portfolio p
                        CROSS JOIN LATERAL jsonb_array_elements(
                            CASE
                                WHEN jsonb_typeof(p.allocations->'holdingList') = 'array'
                                THEN p.allocations->'holdingList'
                                ELSE '[]'::jsonb
                            END
                        ) AS holding
                        WHERE holding->>'holdingType' ILIKE '%Equity%'
                          AND holding->>'securityName' IS NOT NULL
                          AND TRIM(holding->>'securityName') != ''
                    )
                    SELECT asset_name, SUM(val) as total_value
                    FROM CombinedHoldings
                    WHERE val > 0
                    GROUP BY asset_name
                    ORDER BY total_value DESC
                    LIMIT ?;
            """;

        try {
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql, limit);
            if (rows.isEmpty()) return "No holdings found in the portfolio.";

            StringBuilder sb = new StringBuilder("Top " + limit + " Overall Holdings (Direct + Indirect):\n");
            for (int i = 0; i < rows.size(); i++) {
                String name = (String) rows.get(i).get("asset_name");
                BigDecimal value = new BigDecimal(rows.get(i).get("total_value").toString());
                sb.append(i + 1).append(". ").append(name)
                        .append(" - ₹").append(value.setScale(2, RoundingMode.HALF_UP)).append("\n");
            }
            sb.append("\nPresent this exact list to the user.");
            return sb.toString();
        } catch (Exception e) {
            return "Database error while calculating top holdings.";
        }
    }

    @Tool("""
        CRITICAL TOOL: Generates a complete breakdown of all industry sectors the user is invested in.
        Trigger this tool ANYTIME the user asks "What sectors am I invested in?", "Show my sector allocation", or "Industry breakdown".
        This tool requires no arguments. Just call it.
        """)
    public String getAllSectorAllocations() {
        System.out.println("--> [TOOL] Triggered: getAllSectorAllocations");

        // Aggregates all valid sectors from the JSONB allocations
        String sql = """
            SELECT holding->>'sector' as sector_name,
                   SUM(p.current_value * (CAST(holding->>'weighting' AS NUMERIC) / 100)) as total_value
            FROM portfolio p, jsonb_array_elements(p.allocations->'holdingList') AS holding
            WHERE holding->>'sector' IS NOT NULL AND holding->>'sector' != ''
            GROUP BY holding->>'sector'
            ORDER BY total_value DESC
            """;

        try {
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql);
            if (rows.isEmpty()) return "No sector data is currently available in your portfolio.";

            BigDecimal grandTotal = BigDecimal.ZERO;
            for (Map<String, Object> row : rows) {
                grandTotal = grandTotal.add(new BigDecimal(row.get("total_value").toString()));
            }

            StringBuilder sb = new StringBuilder("Complete Sector Allocation:\n");
            for (Map<String, Object> row : rows) {
                String sector = (String) row.get("sector_name");
                BigDecimal value = new BigDecimal(row.get("total_value").toString());
                BigDecimal percentage = value.divide(grandTotal, 4, RoundingMode.HALF_UP).multiply(new BigDecimal("100"));

                sb.append("- ").append(sector).append(": ₹").append(value.setScale(2, RoundingMode.HALF_UP))
                        .append(" (").append(percentage.setScale(2, RoundingMode.HALF_UP)).append("%)\n");
            }
            sb.append("\nRelay this complete breakdown to the user.");
            return sb.toString();
        } catch (Exception e) {
            return "Database error while calculating sector allocations.";
        }
    }



    /**
     * Safely normalizes the search term without destroying specific stock names.
     */
    private String normalizeSearchTerm(String input) {
        if (input == null || input.isBlank()) return "";
        String clean = input.toLowerCase().trim();

        // 1. Sector Mappings
        if (clean.matches(".*\\b(tech|technology|it|software|computers)\\b.*")) return TECHNOLOGY.sector();
        if (clean.matches(".*\\b(finance|financial|financials|banks?|banking|bfsi)\\b.*")) return FINANCIAL_SERVICES.sector();
        if (clean.matches(".*\\b(cyclical|discretionary|auto|cars?|automotive|retail|consumer cyclical)\\b.*")) return CONSUMER_CYCLICAL.sector();
        if (clean.matches(".*\\b(defensive|fmcg|staples|consumer defensive|goods)\\b.*")) return CONSUMER_DEFENSIVE.sector();
        if (clean.matches(".*\\b(energy|oil|gas|power|grid)\\b.*")) return ENERGY.sector();
        if (clean.matches(".*\\b(health|healthcare|pharma|medical|biotech|hospital?)\\b.*")) return HEALTHCARE.sector();
        if (clean.matches(".*\\b(communication|telecom|media|internet|network)\\b.*")) return COMMUNICATION_SERVICES.sector();
        if (clean.matches(".*\\b(real estate|property|reit|realestate)\\b.*")) return REAL_ESTATE.sector();
        if (clean.matches(".*\\b(industrials?|manufacturing|capital goods|machinery|defense)\\b.*")) return INDUSTRIALS.sector();
        if (clean.matches(".*\\b(utilities|water|electricity|grid)\\b.*")) return UTILITIES.sector();
        if (clean.matches(".*\\b(materials?|basic materials|metals|mining|chemicals|chemical|metal|steel)\\b.*")) return BASIC_MATERIALS.sector();

        // 2. Holding Type / Asset Class Mappings
        if (clean.matches(".*\\b(bond|bonds|fixed|debt)\\b.*")) return BOND.type(); // Replace with BOND.type() if applicable
        if (clean.matches(".*\\b(equities|stock|stocks|shares|equity)\\b.*")) return EQUITY.type(); // Replace with EQUITY.type()
        if (clean.matches(".*\\b(cash|liquid|money)\\b.*")) return CASH.type();
        if (clean.matches(".*\\b(gold|silver|metal|commodity|commodities)\\b.*")) return GOLD.type(); // Adjust to your DB's commodity string

        if (clean.matches(".*\\b(mf|mutual fund|mutual funds|mutualfund)\\b.*")) return AssetClass.MUTUAL_FUND.asset();
        if (clean.matches(".*\\b(equities|stock|stocks|shares|equity)\\b.*")) return AssetClass.EQUITY.asset();
        if (clean.matches(".*\\b(bond|bonds|fixed|debt)\\b.*")) return AssetClass.DEBT.asset();
        if (clean.matches(".*\\b(cash|liquid|money)\\b.*")) return AssetClass.CASH.asset();
        if (clean.matches(".*\\b(gold)\\b.*")) return AssetClass.GOLD.asset();
        if (clean.matches(".*\\b(commodity|commodities|silver|metal)\\b.*")) return AssetClass.COMMODITY.asset();
        // 3. Fallback: Return raw input for specific asset names (e.g., "HDFC Bank")
        return input.trim();
    }

    // ==========================================
    // INTERNAL NORMALIZERS (CANONICAL MAPPING)
    // ==========================================

    /**
     * Prevents the LLM from hallucinating column names.
     * Maps user intent to strict JSONB keys.
     */
    private String normalizeDimension(String input) {
        if (input == null) return "sector";
        String clean = input.toLowerCase().trim();

        if (clean.contains("sector") || clean.contains("industry")) return "sector";
        if (clean.contains("type") || clean.contains("class") || clean.contains("category")) return "holdingType";
        if (clean.contains("asset") || clean.contains("name") || clean.contains("stock")) return "asset_name";

        return "sector"; // Safe default
    }

    /**
     * Maps conversational slang to exact database strings for nested values.
     */
    private String normalizeTargetName(String dimension, String input) {
        if (input == null) return "";
        String clean = input.toLowerCase().trim();

        if (dimension.equals("sector")) {
            // 1. Technology
            if (clean.matches(".*\\b(tech|technology|it|software|computers)\\b.*")) return TECHNOLOGY.sector();

            // 2. Financial Services
            if (clean.matches(".*\\b(finance|financial|financials|banks?|banking|bfsi)\\b.*")) return FINANCIAL_SERVICES.sector();

            // 3. Consumer Cyclical (Discretionary)
            if (clean.matches(".*\\b(cyclical|discretionary|auto|cars?|automotive|retail|consumer cyclical)\\b.*")) return CONSUMER_CYCLICAL.sector();

            // 4. Consumer Defensive (Staples/FMCG)
            if (clean.matches(".*\\b(defensive|fmcg|staples|consumer defensive|goods)\\b.*")) return CONSUMER_DEFENSIVE.sector();

            // 5. Energy
            if (clean.matches(".*\\b(energy|oil|gas|power|grid)\\b.*")) return ENERGY.sector();

            // 6. Healthcare
            if (clean.matches(".*\\b(health|healthcare|pharma|medical|biotech|hospital?)\\b.*")) return HEALTHCARE.sector();

            // 7. Communication Services
            if (clean.matches(".*\\b(communication|telecom|media|internet|network)\\b.*")) return COMMUNICATION_SERVICES.sector();

            // 8. Real Estate
            if (clean.matches(".*\\b(real estate|property|reit|realestate)\\b.*")) return REAL_ESTATE.sector();

            // 9. Industrials
            if (clean.matches(".*\\b(industrials?|manufacturing|capital goods|machinery|defense)\\b.*")) return INDUSTRIALS.sector();

            // 10. Utilities
            if (clean.matches(".*\\b(utilities|water|electricity|grid)\\b.*")) return UTILITIES.sector();

            // 11. Basic Materials
            if (clean.matches(".*\\b(materials?|basic materials|metals|mining|chemicals|chemical|metal|steel)\\b.*")) return BASIC_MATERIALS.sector();
        }
        else if (dimension.equals("holdingType")) {
            if (clean.matches(".*\\b(equity|stock|stocks|shares)\\b.*")) return EQUITY.type();
            if (clean.matches(".*\\b(bond|bonds|fixed)\\b.*")) return BOND.type();
            if (clean.matches(".*\\b(cash|liquid|money)\\b.*")) return CASH.type();
            if (clean.matches(".*\\b(debt|loan)\\b.*")) return DEBT.type();
        }

        // Fallback: If no regex matches, return the raw input to let PostgreSQL ILIKE try its best
        return clean;
    }


}
