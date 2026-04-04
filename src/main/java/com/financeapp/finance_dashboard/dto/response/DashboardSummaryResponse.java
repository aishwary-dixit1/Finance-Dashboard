package com.financeapp.finance_dashboard.dto.response;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Data
@Builder
public class DashboardSummaryResponse {
    private BigDecimal totalIncome;
    private BigDecimal totalExpense;
    private BigDecimal netBalance;
    private Map<String, BigDecimal> categoryTotals;
    private List<MonthlySummary> monthlySummary;
    private List<FinancialRecordResponse> recentTransactions;

    @Data
    @Builder
    public static class MonthlySummary {
        private int year;
        private int month;
        private BigDecimal totalIncome;
        private BigDecimal totalExpense;
        private BigDecimal net;
    }
}
