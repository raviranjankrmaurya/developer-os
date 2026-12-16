package com.raviranjan.os.service;

import com.raviranjan.os.domain.entity.User;
import com.raviranjan.os.exception.ResourceNotFoundException;
import com.raviranjan.os.repository.UserRepository;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Shared plumbing for the owner-scoped content services.
 *
 * <p>Every one of them resolves the owner the same way and reports a foreign or missing row the
 * same way, so the two rules live in exactly one place.</p>
 */
@Component
public class OwnedContentSupport {

    private final UserRepository userRepository;

    public OwnedContentSupport(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public User requireOwner(UUID ownerId) {
        return userRepository.findByIdAndDeletedAtIsNull(ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", ownerId));
    }

    public ResourceNotFoundException notFound(String entity, UUID id) {
        return new ResourceNotFoundException(entity, "id", id);
    }

    public boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
