package com.financeapp.finance_dashboard.entity;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "users")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User {

    @Id
    private String id;

    private String name;

    @Indexed(unique = true)
    private String email;

    private String password;

    private Role role;

    @Builder.Default
    private UserStatus status = UserStatus.ACTIVE;

    public enum Role {
        VIEWER, ANALYST, ADMIN
    }

    public enum UserStatus {
        ACTIVE, INACTIVE
    }
}
