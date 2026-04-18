package com.example.itsupport.service;

import com.example.itsupport.model.AppUser;
import com.example.itsupport.repository.AppUserRepository;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

/**
 * Service layer for {@link AppUser}.
 * Backed by {@link AppUserRepository} / MySQL.
 */
@Service
@Transactional
public class UserService {

    private final AppUserRepository repo;
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public UserService(AppUserRepository repo) {
        this.repo = repo;
    }

    // -- Read -----------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<AppUser> findAll() {
        return repo.findAll();
    }

    @Transactional(readOnly = true)
    public Optional<AppUser> findById(Long id) {
        return repo.findById(id);
    }

    @Transactional(readOnly = true)
    public Optional<AppUser> findByUsername(String username) {
        return repo.findByUsername(username);
    }

    @Transactional(readOnly = true)
    public boolean usernameExists(String username) {
        return repo.existsByUsername(username);
    }

    @Transactional(readOnly = true)
    public boolean usernameExistsForOtherUser(String username, Long excludeId) {
        return repo.existsByUsernameAndIdNot(username, excludeId);
    }

    // -- Write ----------------------------------------------------------------

    public AppUser createUser(AppUser user) {
        return repo.save(user);
    }

    /**
     * Update user fields. Password is only re-hashed when a non-blank raw
     * password is provided; otherwise the existing hash is kept.
     */
    public AppUser updateUser(AppUser updated, String rawPassword) {
        AppUser existing = repo.findById(updated.getId())
                .orElseThrow(() -> new NoSuchElementException("User not found: " + updated.getId()));

        existing.setUsername(updated.getUsername());
        existing.setFullName(updated.getFullName());
        existing.setRole(updated.getRole());
        existing.setEnabled(updated.isEnabled());

        if (rawPassword != null && !rawPassword.isBlank()) {
            existing.setPassword(passwordEncoder.encode(rawPassword));
        }
        return repo.save(existing);
    }

    public void deleteById(Long id) {
        repo.deleteById(id);
    }

    public PasswordEncoder getPasswordEncoder() {
        return passwordEncoder;
    }
}
