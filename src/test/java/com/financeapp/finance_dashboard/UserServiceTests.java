package com.financeapp.finance_dashboard;

import com.financeapp.finance_dashboard.dto.request.CreateUserRequest;
import com.financeapp.finance_dashboard.dto.response.UserResponse;
import com.financeapp.finance_dashboard.entity.User;
import com.financeapp.finance_dashboard.exception.DuplicateResourceException;
import com.financeapp.finance_dashboard.exception.ResourceNotFoundException;
import com.financeapp.finance_dashboard.repository.UserRepository;
import com.financeapp.finance_dashboard.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class UserServiceTests {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService userService;

    private CreateUserRequest createRequest;

    @BeforeEach
    void setUp() {
        createRequest = new CreateUserRequest();
        createRequest.setName("Alice");
        createRequest.setEmail("alice@example.com");
        createRequest.setPassword("secret123");
        createRequest.setRole(User.Role.ANALYST);
    }

    @Test
    void createUser_success() {
        when(userRepository.existsByEmail(anyString())).thenReturn(false);
        when(passwordEncoder.encode(anyString())).thenReturn("encoded");

        User saved = User.builder()
                .id("u1").name("Alice").email("alice@example.com")
                .password("encoded").role(User.Role.ANALYST).status(User.UserStatus.ACTIVE)
                .build();
        when(userRepository.save(any(User.class))).thenReturn(saved);

        UserResponse response = userService.createUser(createRequest);

        assertThat(response.getEmail()).isEqualTo("alice@example.com");
        assertThat(response.getRole()).isEqualTo(User.Role.ANALYST);
        verify(userRepository).save(any(User.class));
    }

    @Test
    void createUser_duplicateEmail_throwsDuplicateResourceException() {
        when(userRepository.existsByEmail(anyString())).thenReturn(true);

        assertThatThrownBy(() -> userService.createUser(createRequest))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("Email already in use");

        verify(userRepository, never()).save(any());
    }

    @Test
    void getUserById_notFound_throwsResourceNotFoundException() {
        when(userRepository.findById(anyString())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.getUserById("nonexistent"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("User not found");
    }

    @Test
    void setUserStatus_deactivatesUser() {
        User user = User.builder()
                .id("u1").name("Bob").email("bob@example.com")
                .role(User.Role.VIEWER).status(User.UserStatus.ACTIVE)
                .build();
        when(userRepository.findById("u1")).thenReturn(Optional.of(user));
        when(userRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        UserResponse response = userService.setUserStatus("u1", User.UserStatus.INACTIVE);

        assertThat(response.getStatus()).isEqualTo(User.UserStatus.INACTIVE);
    }
}
