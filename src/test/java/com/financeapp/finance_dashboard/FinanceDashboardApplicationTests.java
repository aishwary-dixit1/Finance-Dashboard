package com.financeapp.finance_dashboard;

import com.financeapp.finance_dashboard.dto.request.FinancialRecordRequest;
import com.financeapp.finance_dashboard.dto.response.FinancialRecordResponse;
import com.financeapp.finance_dashboard.entity.FinancialRecord;
import com.financeapp.finance_dashboard.entity.User;
import com.financeapp.finance_dashboard.exception.ResourceNotFoundException;
import com.financeapp.finance_dashboard.repository.FinancialRecordRepository;
import com.financeapp.finance_dashboard.repository.UserRepository;
import com.financeapp.finance_dashboard.service.FinancialRecordService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FinanceDashboardApplicationTests {
    @Mock
    private FinancialRecordRepository recordRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private FinancialRecordService recordService;

    private final String ADMIN_EMAIL = "admin@example.com";
    private final String USER_ID = "user123";

    @BeforeEach
    void setUpSecurityContext() {
        UserDetails ud = org.springframework.security.core.userdetails.User.builder()
                .username(ADMIN_EMAIL).password("pw")
                .authorities(List.of(new SimpleGrantedAuthority("ROLE_ADMIN")))
                .build();
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(ud, null, ud.getAuthorities())
        );

        User adminUser = User.builder().id(USER_ID).email(ADMIN_EMAIL).role(User.Role.ADMIN).build();
        when(userRepository.findByEmail(ADMIN_EMAIL)).thenReturn(Optional.of(adminUser));
    }

    @Test
    void createRecord_success() {
        FinancialRecordRequest request = new FinancialRecordRequest();
        request.setAmount(new BigDecimal("500.00"));
        request.setType(FinancialRecord.RecordType.INCOME);
        request.setCategory("Salary");
        request.setDate(LocalDate.now());
        request.setDescription("Monthly salary");

        FinancialRecord saved = FinancialRecord.builder()
                .id("r1").amount(request.getAmount()).type(request.getType())
                .category("Salary").date(LocalDate.now()).createdBy(USER_ID)
                .createdAt(LocalDateTime.now()).updatedAt(LocalDateTime.now())
                .deleted(false).build();

        when(recordRepository.save(any(FinancialRecord.class))).thenReturn(saved);

        FinancialRecordResponse response = recordService.createRecord(request);

        assertThat(response.getAmount()).isEqualByComparingTo("500.00");
        assertThat(response.getType()).isEqualTo(FinancialRecord.RecordType.INCOME);
        assertThat(response.getCreatedBy()).isEqualTo(USER_ID);
    }

    @Test
    void softDeleteRecord_marksAsDeleted() {
        FinancialRecord record = FinancialRecord.builder()
                .id("r1").deleted(false).build();
        when(recordRepository.findByIdAndDeletedFalse("r1")).thenReturn(Optional.of(record));
        when(recordRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        recordService.softDeleteRecord("r1");

        assertThat(record.isDeleted()).isTrue();
        verify(recordRepository).save(record);
    }

    @Test
    void getRecordById_notFound_throwsException() {
        when(recordRepository.findByIdAndDeletedFalse("bad-id")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> recordService.getRecordById("bad-id"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Financial record not found");
    }

}
