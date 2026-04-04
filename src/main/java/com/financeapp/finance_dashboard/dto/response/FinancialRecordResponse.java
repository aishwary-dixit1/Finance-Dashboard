package com.financeapp.finance_dashboard.dto.response;

import com.financeapp.finance_dashboard.entity.FinancialRecord;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
public class FinancialRecordResponse {
    private String id;
    private BigDecimal amount;
    private FinancialRecord.RecordType type;
    private String category;
    private LocalDate date;
    private String description;
    private String createdBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
