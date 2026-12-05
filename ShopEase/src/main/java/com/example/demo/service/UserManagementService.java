package com.example.demo.service;

import com.example.demo.entity.AppUser;
import com.example.demo.entity.Role;
import com.example.demo.repository.AppUserRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserManagementService {
    private final AppUserRepository users;

    public UserManagementService(AppUserRepository users) {
        this.users = users;
    }

    @Transactional(readOnly = true)
    public List<AppUser> findCustomers() {
        return users.findAllByRoleOrderByNameAsc(Role.CUSTOMER);
    }

    @Transactional
    public void setCustomerEnabled(Long userId, boolean enabled) {
        AppUser user = users.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User account not found."));
        if (user.getRole() != Role.CUSTOMER) {
            throw new IllegalArgumentException("Only customer accounts can be managed here.");
        }
        user.setEnabled(enabled);
        users.save(user);
    }
}
