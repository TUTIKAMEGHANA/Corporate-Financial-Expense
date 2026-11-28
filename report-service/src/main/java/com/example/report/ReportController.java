package com.example.report;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private final RestClient client;
    private final String expenseServiceUrl;

    public ReportController(
            RestClient client,
            @Value("${expense.service.url}") String expenseServiceUrl) {
        this.client = client;
        this.expenseServiceUrl = expenseServiceUrl;
    }

    @GetMapping("/summary")
    public Map<String, Object> summary() {

        Expense[] expenses = client.get()
                .uri(expenseServiceUrl + "/api/expenses")
                .retrieve()
                .body(Expense[].class);

        if (expenses == null) {
            expenses = new Expense[0];
        }

        double total = Arrays.stream(expenses)
                .mapToDouble(Expense::amount)
                .sum();

        Map<String, Double> byCategory = Arrays.stream(expenses)
                .collect(Collectors.groupingBy(
                        Expense::category,
                        Collectors.summingDouble(Expense::amount)
                ));

        return Map.of(
                "budget", 100000,
                "totalExpenses", total,
                "remainingBudget", 100000 - total,
                "transactions", expenses.length,
                "byCategory", byCategory
        );
    }

    record Expense(long id, String description, String category,
                   double amount, String date) {}
}
