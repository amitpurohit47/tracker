package com.finance.tracker.service.tools;

import com.finance.tracker.model.QueryAst;

public interface QueryTool {
    String execute(QueryAst queryAst);
}
