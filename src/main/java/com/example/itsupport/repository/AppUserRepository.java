package com.example.itsupport.repository;

import com.example.itsupport.model.AppUser;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface AppUserRepository extends JpaRepository<AppUser, Long> {

    Optional<AppUser> findByUsername(String username);

    boolean existsByUsername(String username);

    /** Used to validate uniqueness on edit (exclude current user's own username). */
    boolean existsByUsernameAndIdNot(String username, Long id);
}
