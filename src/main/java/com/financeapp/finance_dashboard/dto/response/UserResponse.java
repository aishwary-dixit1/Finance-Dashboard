package com.financeapp.finance_dashboard.dto.response;

import com.financeapp.finance_dashboard.entity.User;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class UserResponse {
    private String id;
    private String name;
    private String email;
    private User.Role role;
    private User.UserStatus status;
}
