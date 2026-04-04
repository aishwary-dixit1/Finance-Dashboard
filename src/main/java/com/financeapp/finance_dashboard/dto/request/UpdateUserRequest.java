package com.financeapp.finance_dashboard.dto.request;

import com.financeapp.finance_dashboard.entity.User;
import lombok.Data;

@Data
public class UpdateUserRequest {
    private String name;
    private User.Role role;
    private User.UserStatus status;
}
