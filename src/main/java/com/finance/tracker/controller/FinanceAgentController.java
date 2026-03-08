package com.finance.tracker.controller;

import com.finance.tracker.agent.FinanceAgent;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.http.HttpTimeoutException;

@RestController
@CrossOrigin("*")
@RequestMapping("/api")
@RequiredArgsConstructor
public class FinanceAgentController {

    private final FinanceAgent agent;

    @GetMapping("/ask")
    public ResponseEntity<String> askAgent(@RequestParam String prompt) {
        try {
            String response = agent.ask(prompt);
            return ResponseEntity.ok(response);
        } catch (HttpTimeoutException e) {
            return ResponseEntity.status(HttpStatus.REQUEST_TIMEOUT).body("Request Timed Out");
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Something went wrong");
        }
    }
}
