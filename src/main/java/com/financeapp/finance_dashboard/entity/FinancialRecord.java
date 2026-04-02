package com.financeapp.finance_dashboard.entity;


import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Document(collection = "financial_records")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FinancialRecord {

    @Id
    private String id;

    private BigDecimal amount;

    private RecordType type;

    @Indexed
    private String category;

    @Indexed
    private LocalDate date;

    private String description;

    private String createdBy; // User ID reference

    @Builder.Default
    private boolean deleted = false;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    public enum RecordType {
        INCOME, EXPENSE
    }
}
