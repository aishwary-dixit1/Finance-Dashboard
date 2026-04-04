package com.financeapp.finance_dashboard.service;

import com.financeapp.finance_dashboard.dto.request.CreateUserRequest;
import com.financeapp.finance_dashboard.dto.request.UpdateUserRequest;
import com.financeapp.finance_dashboard.dto.response.UserResponse;
import com.financeapp.finance_dashboard.entity.User;
import com.financeapp.finance_dashboard.exception.DuplicateResourceException;
import com.financeapp.finance_dashboard.exception.ResourceNotFoundException;
import com.financeapp.finance_dashboard.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserResponse createUser(CreateUserRequest request) {
        if(userRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateResourceException("Email already in use: " + request.getEmail());
        }

        User user = User.builder()
                .name(request.getName())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .role(request.getRole())
                .status(User.UserStatus.ACTIVE)
                .build();

        return toResponse(userRepository.save(user));
    }

    public List<UserResponse> getAllUsers() {
        return userRepository.findAll().stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    public UserResponse getUserById(String id) {
        return toResponse(findUserOrThrow(id));
    }

    public UserResponse updateUser(String id, UpdateUserRequest request) {
        User user = findUserOrThrow(id);

        if (request.getName() != null) user.setName(request.getName());
        if (request.getRole() != null) user.setRole(request.getRole());
        if (request.getStatus() != null) user.setStatus(request.getStatus());

        return toResponse(userRepository.save(user));
    }

    public void deleteUser(String id) {
        if (!userRepository.existsById(id)) {
            throw new ResourceNotFoundException("User not found: " + id);
        }
        userRepository.deleteById(id);
    }

    public UserResponse setUserStatus(String id, User.UserStatus status) {
        User user = findUserOrThrow(id);
        user.setStatus(status);
        return toResponse(userRepository.save(user));
    }

    private User findUserOrThrow(String id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + id));
    }

    private UserResponse toResponse(User user) {
        return UserResponse.builder()
                .id(user.getId())
                .name(user.getName())
                .email(user.getEmail())
                .role(user.getRole())
                .status(user.getStatus())
                .build();
    }

}
