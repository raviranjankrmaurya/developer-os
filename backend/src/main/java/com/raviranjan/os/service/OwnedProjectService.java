package com.raviranjan.os.service;

import com.raviranjan.os.dto.user.OwnedProjectRequest;
import com.raviranjan.os.dto.user.OwnedProjectResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

/** CRUD over a portfolio owner's own projects. Every method is scoped by owner id. */
public interface OwnedProjectService {

    Page<OwnedProjectResponse> list(UUID ownerId, Pageable pageable);

    OwnedProjectResponse get(UUID ownerId, UUID projectId);

    OwnedProjectResponse create(UUID ownerId, OwnedProjectRequest request);

    OwnedProjectResponse update(UUID ownerId, UUID projectId, OwnedProjectRequest request);

    void delete(UUID ownerId, UUID projectId);
}
