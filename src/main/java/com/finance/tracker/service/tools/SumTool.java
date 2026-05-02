package com.finance.tracker.service.tools;

import com.finance.tracker.model.QueryAst;
import org.springframework.stereotype.Service;

@Service
public class SumTool implements QueryTool {
    @Override
    public String execute(QueryAst queryAst) {
        StringBuilder result = new StringBuilder();
        
        return result.toString();
    }
}
