package com.finance.tracker.service.tools;

import com.finance.tracker.utils.IntentType;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

import static com.finance.tracker.utils.IntentType.*;

@Component
public class QueryToolFactory {

    private final Map<IntentType, QueryTool> intentTypeQueryToolMap;

    public QueryToolFactory() {
        intentTypeQueryToolMap = new HashMap<>();
        intentTypeQueryToolMap.put(LIST, new ListTool());
        intentTypeQueryToolMap.put(SUM, new SumTool());
        intentTypeQueryToolMap.put(OVERLAP, new OverlapTool());
    }

    public QueryTool getQueryTool(IntentType intent) {
        return intentTypeQueryToolMap.getOrDefault(intent, null);
    }

}
