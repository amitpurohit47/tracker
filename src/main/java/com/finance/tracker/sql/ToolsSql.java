package com.finance.tracker.sql;


public class ToolsSql {

    public static final String OVERALL_PERFORMANCE = "SELECT SUM(invested_value) as total_invested, SUM(current_value) as total_current FROM portfolio";
    public static final String MACRO_ASSET_BREAKDOWN = """
            SELECT asset_class, SUM(current_value) as class_value 
            FROM portfolio 
            GROUP BY asset_class 
            ORDER BY class_value DESC
            """;
    public static final String SIP_CASHFLOW = """
            SELECT asset_name, sip_amount, sip_date 
            FROM portfolio 
            WHERE is_sip_active = true 
            ORDER BY sip_date ASC
            """;

}
