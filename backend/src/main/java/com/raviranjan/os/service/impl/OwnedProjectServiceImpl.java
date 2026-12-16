package com.raviranjan.os.service.impl;

import com.raviranjan.os.domain.entity.Project;
import com.raviranjan.os.domain.entity.User;
import com.raviranjan.os.domain.enums.ProjectStatus;
import com.raviranjan.os.dto.user.OwnedProjectRequest;
import com.raviranjan.os.dto.user.OwnedProjectResponse;
import com.raviranjan.os.exception.BadRequestException;
import com.raviranjan.os.exception.ResourceNotFoundException;
import com.raviranjan.os.repository.ProjectRepository;
import com.raviranjan.os.repository.UserRepository;
import com.raviranjan.os.service.OwnedProjectService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

@Service
public class OwnedProjectServiceImpl implements OwnedProjectService {

    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;

    public OwnedProjectServiceImpl(ProjectRepository projectRepository, UserRepository userRepository) {
        this.projectRepository = projectRepository;
        this.userRepository = userRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<OwnedProjectResponse> list(UUID ownerId, Pageable pageable) {
        return projectRepository.findByUserIdAndDeletedAtIsNull(ownerId, pageable)
                .map(OwnedProjectResponse::from);
    }

    @Override
    @Transactional(readOnly = true)
    public OwnedProjectResponse get(UUID ownerId, UUID projectId) {
        return OwnedProjectResponse.from(requireOwned(ownerId, projectId));
    }

    @Override
    @Transactional
    public OwnedProjectResponse create(UUID ownerId, OwnedProjectRequest request) {
        User owner = userRepository.findByIdAndDeletedAtIsNull(ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", ownerId));

        Project project = new Project();
        project.setUser(owner);
        project.setSlug(uniqueSlug(request.getSlug() != null ? request.getSlug() : request.getTitle(), null));
        apply(project, request);
        return OwnedProjectResponse.from(projectRepository.save(project));
    }

    @Override
    @Transactional
    public OwnedProjectResponse update(UUID ownerId, UUID projectId, OwnedProjectRequest request) {
        Project project = requireOwned(ownerId, projectId);
        String requestedSlug = request.getSlug() != null ? request.getSlug() : request.getTitle();
        String newSlug = uniqueSlug(requestedSlug, project);
        project.setSlug(newSlug);
        apply(project, request);
        return OwnedProjectResponse.from(projectRepository.save(project));
    }

    @Override
    @Transactional
    public void delete(UUID ownerId, UUID projectId) {
        Project project = requireOwned(ownerId, projectId);
        project.setDeletedAt(Instant.now());
        projectRepository.save(project);
    }

    /**
     * Loads a project only when it belongs to the caller. A project owned by somebody else and a
     * project that does not exist produce the same 404, so the API never confirms another user's
     * record exists.
     */
    private Project requireOwned(UUID ownerId, UUID projectId) {
        return projectRepository.findByIdAndUserIdAndDeletedAtIsNull(projectId, ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("Project", "id", projectId));
    }

    private void apply(Project project, OwnedProjectRequest request) {
        project.setTitle(trim(request.getTitle()));
        project.setShortSummary(trim(request.getShortSummary()));
        project.setFullDescription(trim(request.getFullDescription()));
        if (request.getCategory() != null) {
            project.setCategory(trim(request.getCategory()));
        }
        project.setLiveDemoUrl(trim(request.getLiveDemoUrl()));
        project.setGithubRepoUrl(trim(request.getGithubRepoUrl()));
        project.setFeaturedImageUrl(trim(request.getFeaturedImageUrl()));
        if (request.getFeatured() != null) {
            project.setFeatured(request.getFeatured());
        }
        if (request.getDisplayOrder() != null) {
            project.setDisplayOrder(request.getDisplayOrder());
        }
        project.setStatus(resolveStatus(request.getStatus()));
    }

    /**
     * Publishing is not available yet: the public portfolio engine that renders a per-user
     * portfolio does not exist, so a published user project would surface on the single-tenant
     * public site. Projects stay in draft until that engine ships.
     */
    private ProjectStatus resolveStatus(String status) {
        if (status == null || status.isBlank()) {
            return ProjectStatus.DRAFT;
        }
        String normalized = status.trim().toUpperCase(Locale.ROOT);
        if ("DRAFT".equals(normalized)) {
            return ProjectStatus.DRAFT;
        }
        if ("PUBLISHED".equals(normalized)) {
            throw new BadRequestException(
                    "Publishing a project is not available yet. Projects stay in draft until the public "
                            + "portfolio engine is released.");
        }
        throw new BadRequestException("Status must be DRAFT");
    }

    private String uniqueSlug(String source, Project self) {
        String base = slugify(source);
        String candidate = base;
        int suffix = 2;
        while (true) {
            var existing = projectRepository.findBySlug(candidate);
            if (existing.isEmpty() || (self != null && existing.get().getId().equals(self.getId()))) {
                return candidate;
            }
            candidate = base + "-" + suffix++;
        }
    }

    private String slugify(String value) {
        String base = value == null ? "" : value.trim().toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-+|-+$)", "");
        if (base.isEmpty()) {
            base = "project";
        }
        return base.length() > 120 ? base.substring(0, 120) : base;
    }

    private String trim(String value) {
        return value == null ? null : value.trim();
    }
}
