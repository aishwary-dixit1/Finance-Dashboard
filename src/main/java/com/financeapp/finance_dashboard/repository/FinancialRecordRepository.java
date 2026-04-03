package com.financeapp.finance_dashboard.repository;

import com.financeapp.finance_dashboard.entity.FinancialRecord;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.LocalDate;
import java.util.Optional;

public interface FinancialRecordRepository extends MongoRepository<FinancialRecord, String> {

    Page<FinancialRecord> findByDeletedFalse(Pageable pageable);

    Page<FinancialRecord> findByDeletedFalseAndType(FinancialRecord.RecordType type, Pageable pageable);

    Page<FinancialRecord> findByDeletedFalseAndCategory(String category, Pageable pageable);

    Page<FinancialRecord> findByDeletedFalseAndDateBetween(LocalDate from, LocalDate to, Pageable pageable);

    Page<FinancialRecord> findByDeletedFalseAndTypeAndCategory(
            FinancialRecord.RecordType type, String category, Pageable pageable);

    Page<FinancialRecord> findByDeletedFalseAndDateBetweenAndType(
            LocalDate from, LocalDate to, FinancialRecord.RecordType type, Pageable pageable);

    Page<FinancialRecord> findByDeletedFalseAndDateBetweenAndCategory(
            LocalDate from, LocalDate to, String category, Pageable pageable);

    Page<FinancialRecord> findByDeletedFalseAndDateBetweenAndTypeAndCategory(
            LocalDate from, LocalDate to, FinancialRecord.RecordType type, String category, Pageable pageable);

    Page<FinancialRecord> findByDeletedFalseAndDescriptionContainingIgnoreCaseOrDeletedFalseAndCategoryContainingIgnoreCase(
            String descKeyword, String catKeyword, Pageable pageable);

    Optional<FinancialRecord> findByIdAndDeletedFalse(String id);

}
