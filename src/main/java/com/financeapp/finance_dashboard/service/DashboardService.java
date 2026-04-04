package com.financeapp.finance_dashboard.service;

import com.financeapp.finance_dashboard.dto.response.DashboardSummaryResponse;
import com.financeapp.finance_dashboard.dto.response.FinancialRecordResponse;
import com.financeapp.finance_dashboard.entity.FinancialRecord;
import com.financeapp.finance_dashboard.repository.FinancialRecordRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.*;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.springframework.data.mongodb.core.aggregation.Aggregation.*;
import static org.springframework.data.mongodb.core.aggregation.Aggregation.group;
import static org.springframework.data.mongodb.core.aggregation.Aggregation.match;
import static org.springframework.data.mongodb.core.aggregation.Aggregation.newAggregation;
import static org.springframework.data.mongodb.core.aggregation.Aggregation.project;
import static org.springframework.data.mongodb.core.aggregation.Aggregation.sort;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final MongoTemplate mongoTemplate;
    private final FinancialRecordRepository recordRepository;
    private final FinancialRecordService financialRecordService;

    public DashboardSummaryResponse getSummary() {
        return DashboardSummaryResponse.builder()
                .totalIncome(computeTotal(FinancialRecord.RecordType.INCOME))
                .totalExpense(computeTotal(FinancialRecord.RecordType.EXPENSE))
                .netBalance(computeNetBalance())
                .categoryTotals(computeCategoryTotals())
                .monthlySummary(computeMonthlySummary())
                .recentTransactions(getRecentTransactions(5))
                .build();
    }

    // ── Aggregation: total by type ────────────────────────────────────────────

    private BigDecimal computeTotal(FinancialRecord.RecordType type) {
        MatchOperation matchOp = match(
                Criteria.where("deleted").is(false).and("type").is(type.name())
        );
        GroupOperation groupOp = group().sum("amount").as("total");

        Aggregation agg = newAggregation(matchOp, groupOp);
        AggregationResults<Map> results = mongoTemplate.aggregate(agg, "financial_records", Map.class);

        Map result = results.getUniqueMappedResult();
        if (result == null || result.get("total") == null) return BigDecimal.ZERO;

        Object raw = result.get("total");
        return raw instanceof BigDecimal bd ? bd : new BigDecimal(raw.toString());
    }

    private BigDecimal computeNetBalance() {
        BigDecimal income = computeTotal(FinancialRecord.RecordType.INCOME);
        BigDecimal expense = computeTotal(FinancialRecord.RecordType.EXPENSE);
        return income.subtract(expense);
    }

    // ── Aggregation: totals per category ─────────────────────────────────────

    private Map<String, BigDecimal> computeCategoryTotals() {
        MatchOperation matchOp = match(Criteria.where("deleted").is(false));
        GroupOperation groupOp = group("category").sum("amount").as("total");

        Aggregation agg = newAggregation(matchOp, groupOp);
        AggregationResults<Map> results = mongoTemplate.aggregate(agg, "financial_records", Map.class);

        Map<String, BigDecimal> totals = new LinkedHashMap<>();
        for (Map result : results.getMappedResults()) {
            String category = (String) result.get("_id");
            Object raw = result.get("total");
            BigDecimal total = raw instanceof BigDecimal bd ? bd : new BigDecimal(raw.toString());
            totals.put(category, total);
        }
        return totals;
    }

    // ── Aggregation: monthly income vs expense breakdown ─────────────────────

    private List<DashboardSummaryResponse.MonthlySummary> computeMonthlySummary() {
        /*
         * Pipeline:
         *   1. Filter non-deleted
         *   2. Project year and month from the date field
         *   3. Group by {year, month, type} and sum amount
         *   4. Sort by year desc, month desc
         *
         * We then pivot the results in Java (avoids a complex $cond pipeline).
         */
        MatchOperation matchOp = match(Criteria.where("deleted").is(false));

        ProjectionOperation projectOp = project("amount", "type")
                .and(DateOperators.dateOf("date").year()).as("year")
                .and(DateOperators.dateOf("date").month()).as("month");

        GroupOperation groupOp = group(
                Fields.fields("year", "month", "type")
        ).sum("amount").as("total");

        SortOperation sortOp = sort(Sort.by(
                Sort.Order.desc("_id.year"),
                Sort.Order.desc("_id.month")
        ));

        Aggregation agg = newAggregation(matchOp, projectOp, groupOp, sortOp);
        AggregationResults<Map> results = mongoTemplate.aggregate(agg, "financial_records", Map.class);

        // Pivot: key = "year-month", value = MonthlySummary builder
        Map<String, DashboardSummaryResponse.MonthlySummary.MonthlySummaryBuilder> builderMap = new LinkedHashMap<>();

        for (Map result : results.getMappedResults()) {
            Map id = (Map) result.get("_id");
            int year = (int) id.get("year");
            int month = (int) id.get("month");
            String type = (String) id.get("type");
            Object raw = result.get("total");
            BigDecimal total = raw instanceof BigDecimal bd ? bd : new BigDecimal(raw.toString());

            String key = year + "-" + String.format("%02d", month);
            builderMap.computeIfAbsent(key, k ->
                    DashboardSummaryResponse.MonthlySummary.builder().year(year).month(month)
                            .totalIncome(BigDecimal.ZERO).totalExpense(BigDecimal.ZERO)
            );

            DashboardSummaryResponse.MonthlySummary.MonthlySummaryBuilder builder = builderMap.get(key);
            if ("INCOME".equals(type)) {
                builder.totalIncome(total);
            } else {
                builder.totalExpense(total);
            }
        }

        return builderMap.values().stream()
                .map(b -> {
                    DashboardSummaryResponse.MonthlySummary ms = b.build();
                    ms.setNet(ms.getTotalIncome().subtract(ms.getTotalExpense()));
                    return ms;
                })
                .collect(Collectors.toList());
    }

    // ── Recent transactions (simple query, no aggregation needed) ─────────────

    private List<FinancialRecordResponse> getRecentTransactions(int limit) {
        return recordRepository
                .findByDeletedFalse(PageRequest.of(0, limit, Sort.by(Sort.Direction.DESC, "date")))
                .stream()
                .map(financialRecordService::toResponse)
                .collect(Collectors.toList());
    }
}
