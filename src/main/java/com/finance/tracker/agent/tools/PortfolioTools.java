package com.finance.tracker.agent.tools;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.finance.tracker.model.QueryAst;
import com.finance.tracker.service.tools.QueryTool;
import com.finance.tracker.service.tools.QueryToolFactory;
import com.finance.tracker.utils.IntentType;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;


@Slf4j
@Component
@RequiredArgsConstructor
public class PortfolioTools {

    private final ObjectMapper objectMapper;
    private final QueryToolFactory queryToolFactory;

    @Tool(
            """
                You are an expert Fiduciary agent.
                You are also expert in mapping user intent to strict JSON schema
                This tool MUST be called when user asks for queries regarding Investments, Exposure, Total Value, Weightage related to the user's Portfolio
                Queries related to user's portfolio might be of the form: my stocks, my portfolio, my funds, or any of the listed query types referencing the user himself using (I, my, mine, etc.)
                
                You MUST output ONLY a valid JSON ARRAY of request objects. Do not add markdown formatting, do not explain your thought process, and do not include conversational text. Even if the user asks for one thing, wrap the object in [].
                               
                                ALLOWED INTENTS: "LIST" (for fetching items), "SUM" (for total values/exposure), "OVERLAP" (for finding common holdings between two funds).
                                ALLOWED FIELDS: "asset_class", "asset_name", "sector"
                                ALLOWED OPERATORS: "EQUALS", "CONTAINS", "GREATER_THAN", "LESS_THAN"
                                ALLOWED ORDERING": "desc","asc"
                               
                                SCHEMA EXAMPLES:
                               
                                User: "Show me my top 5 tech stocks."
                                Output:
                                [
                                  {
                                    "intent": "LIST",
                                    "target_entity": "Stocks",
                                    "compare_entity": null,
                                    "filters": [
                                      {"logical_link": "NONE", "field": "sector", "operator": "CONTAINS", "value": "Technology"}
                                    ],
                                    "limit": 5,
                                    "ordering": "desc"
                                  }
                                ]
                               
                                User: "What is my total exposure to HDFC Bank and what is the overlap between Parag Parikh and SBI Flexi?"
                                Output:
                                [
                                  {
                                    "intent": "SUM",
                                    "target_entity": "HDFC Bank",
                                    "compare_entity": null,
                                    "filters": [
                                      {"logical_link": "NONE", "field": "security_name", "operator": "CONTAINS", "value": "HDFC"}
                                    ],
                                    "limit": 1,
                                    "ordering": null
                                  },
                                  {
                                    "intent": "OVERLAP",
                                    "target_entity": "Parag Parikh",
                                    "compare_entity": "SBI Flexi",
                                    "filters": [],
                                    "limit": 50,
                                    "ordering": null
                                  }
                                ]
                                
                                If user asks output from all of the tasks combined, then you must combine those.
                                Translate the current user query into this exact JSON array format now:
            """
    )
    public String getPortfolioAnalytics(
            @P("This is a strictly formatted json array string") String jsonArray
    ) {
        StringBuilder finalResponse = new StringBuilder();
        try {
            List<QueryAst> queries = objectMapper.readValue(jsonArray, new TypeReference<List<QueryAst>>(){});

            // 2. Loop through every request the LLM identified
            for (int i = 0; i < queries.size(); i++) {
                QueryAst ast = queries.get(i);
                finalResponse.append("Result for Query ").append(i + 1).append(":\n");

                if (ast.getIntent() == null) {
                    log.info("In");
                }
                // 3. Route to the correct logic
                QueryTool queryTool = queryToolFactory.getQueryTool(IntentType.valueOf(ast.getIntent()));

                if (queryTool == null) {
                    finalResponse.append("Operation not supported for ").append(ast.getIntent());
                    continue;
                }

                String result = queryTool.execute(ast);

                finalResponse.append(result).append("\n\n");
            }

            return finalResponse.toString();
        } catch (Exception e) {
            log.info(e.getMessage());
            return "Unable to process request";
        }
    }

}
