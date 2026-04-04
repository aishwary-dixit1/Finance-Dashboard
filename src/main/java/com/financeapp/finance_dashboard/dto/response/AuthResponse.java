package com.financeapp.finance_dashboard.dto.response;

import com.financeapp.finance_dashboard.entity.User;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
@AllArgsConstructor
public class AuthResponse {
    private String token;
    private String type;
    private String id;
    private String name;
    private String email;
    private User.Role role;
}
