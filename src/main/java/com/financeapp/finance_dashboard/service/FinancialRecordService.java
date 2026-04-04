package com.financeapp.finance_dashboard.service;

import com.financeapp.finance_dashboard.dto.request.FinancialRecordRequest;
import com.financeapp.finance_dashboard.dto.response.FinancialRecordResponse;
import com.financeapp.finance_dashboard.entity.FinancialRecord;
import com.financeapp.finance_dashboard.exception.ResourceNotFoundException;
import com.financeapp.finance_dashboard.repository.FinancialRecordRepository;
import com.financeapp.finance_dashboard.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class FinancialRecordService {

    private final FinancialRecordRepository recordRepository;
    private final UserRepository userRepository;

    public FinancialRecordResponse createRecord(FinancialRecordRequest request) {
        String userId = resolveCurrentUserId();

        FinancialRecord record = FinancialRecord.builder()
                .amount(request.getAmount())
                .type(request.getType())
                .category(request.getCategory())
                .date(request.getDate())
                .description(request.getDescription())
                .createdBy(userId)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .deleted(false)
                .build();

        return toResponse(recordRepository.save(record));
    }

    public FinancialRecordResponse getRecordById(String id) {
        return toResponse(findActiveOrThrow(id));
    }

    /**
     * Flexible filtered listing. All filter parameters are optional and can be combined.
     */
    public Page<FinancialRecordResponse> getRecords(
            FinancialRecord.RecordType type,
            String category,
            LocalDate from,
            LocalDate to,
            String keyword,
            Pageable pageable) {

        // Keyword search takes priority when provided
        if (keyword != null && !keyword.isBlank()) {
            return recordRepository
                    .findByDeletedFalseAndDescriptionContainingIgnoreCaseOrDeletedFalseAndCategoryContainingIgnoreCase(
                            keyword, keyword, pageable)
                    .map(this::toResponse);
        }

        boolean hasType = type != null;
        boolean hasCategory = category != null && !category.isBlank();
        boolean hasDateRange = from != null && to != null;

        if (hasDateRange && hasType && hasCategory) {
            return recordRepository.findByDeletedFalseAndDateBetweenAndTypeAndCategory(from, to, type, category, pageable).map(this::toResponse);
        }
        if (hasDateRange && hasType) {
            return recordRepository.findByDeletedFalseAndDateBetweenAndType(from, to, type, pageable).map(this::toResponse);
        }
        if (hasDateRange && hasCategory) {
            return recordRepository.findByDeletedFalseAndDateBetweenAndCategory(from, to, category, pageable).map(this::toResponse);
        }
        if (hasDateRange) {
            return recordRepository.findByDeletedFalseAndDateBetween(from, to, pageable).map(this::toResponse);
        }
        if (hasType && hasCategory) {
            return recordRepository.findByDeletedFalseAndTypeAndCategory(type, category, pageable).map(this::toResponse);
        }
        if (hasType) {
            return recordRepository.findByDeletedFalseAndType(type, pageable).map(this::toResponse);
        }
        if (hasCategory) {
            return recordRepository.findByDeletedFalseAndCategory(category, pageable).map(this::toResponse);
        }

        return recordRepository.findByDeletedFalse(pageable).map(this::toResponse);
    }

    public FinancialRecordResponse updateRecord(String id, FinancialRecordRequest request) {
        FinancialRecord record = findActiveOrThrow(id);

        record.setAmount(request.getAmount());
        record.setType(request.getType());
        record.setCategory(request.getCategory());
        record.setDate(request.getDate());
        record.setDescription(request.getDescription());
        record.setUpdatedAt(LocalDateTime.now());

        return toResponse(recordRepository.save(record));
    }

    public void softDeleteRecord(String id) {
        FinancialRecord record = findActiveOrThrow(id);
        record.setDeleted(true);
        record.setUpdatedAt(LocalDateTime.now());
        recordRepository.save(record);
    }

    private FinancialRecord findActiveOrThrow(String id) {
        return recordRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new ResourceNotFoundException("Financial record not found: " + id));
    }

    private String resolveCurrentUserId() {
        Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        String email = (principal instanceof UserDetails ud) ? ud.getUsername() : principal.toString();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found"))
                .getId();
    }

    public FinancialRecordResponse toResponse(FinancialRecord record) {
        return FinancialRecordResponse.builder()
                .id(record.getId())
                .amount(record.getAmount())
                .type(record.getType())
                .category(record.getCategory())
                .date(record.getDate())
                .description(record.getDescription())
                .createdBy(record.getCreatedBy())
                .createdAt(record.getCreatedAt())
                .updatedAt(record.getUpdatedAt())
                .build();
    }
}