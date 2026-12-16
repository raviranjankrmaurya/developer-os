package com.raviranjan.os.service.impl;

import com.raviranjan.os.domain.entity.ContributionStory;
import com.raviranjan.os.dto.story.ContributionStoryDto;
import com.raviranjan.os.exception.BadRequestException;
import com.raviranjan.os.mapper.ContributionStoryMapper;
import com.raviranjan.os.repository.ContributionStoryRepository;
import com.raviranjan.os.service.OwnedStoryService;
import com.raviranjan.os.service.OwnedContentSupport;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class OwnedStoryServiceImpl implements OwnedStoryService {

    private final ContributionStoryRepository repository;
    private final ContributionStoryMapper mapper;
    private final OwnedContentSupport support;

    public OwnedStoryServiceImpl(ContributionStoryRepository repository, ContributionStoryMapper mapper, OwnedContentSupport support) {
        this.repository = repository;
        this.mapper = mapper;
        this.support = support;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ContributionStoryDto> list(UUID ownerId) {
        return repository.findByUserIdOrderByCreatedAtDesc(ownerId).stream()
                .map(mapper::toDto)
                .toList();
    }

    @Override
    @Transactional
    public ContributionStoryDto create(UUID ownerId, ContributionStoryDto request) {
        ContributionStory entity = new ContributionStory();
        entity.setUser(support.requireOwner(ownerId));

        apply(entity, request);
        ContributionStory saved = repository.save(entity);
        return mapper.toDto(saved);
    }

    @Override
    @Transactional
    public ContributionStoryDto update(UUID ownerId, UUID id, ContributionStoryDto request) {
        ContributionStory entity = repository.findByIdAndUserId(id, ownerId)
                .orElseThrow(() -> support.notFound("ContributionStory", id));

        apply(entity, request);
        ContributionStory saved = repository.save(entity);
        return mapper.toDto(saved);
    }

    @Override
    @Transactional
    public void delete(UUID ownerId, UUID id) {
        repository.delete(repository.findByIdAndUserId(id, ownerId)
                .orElseThrow(() -> support.notFound("ContributionStory", id)));
    }

    private void apply(ContributionStory entity, ContributionStoryDto dto) {
        if (dto == null) {
            throw new BadRequestException("Request body is required");
        }
        if (support.isBlank(dto.getTitle()) || support.isBlank(dto.getRepository())
                || support.isBlank(dto.getProblem()) || support.isBlank(dto.getWhatIContributed())) {
            throw new BadRequestException("Title, repository, problem and contribution are required");
        }
        entity.setTitle(dto.getTitle().trim());
        entity.setRepository(dto.getRepository().trim());
        entity.setProblem(dto.getProblem());
        entity.setWhatIContributed(dto.getWhatIContributed());
        entity.setWhyIContributed(dto.getWhyIContributed());
        entity.setWhatILearned(dto.getWhatILearned());
        entity.setImpact(dto.getImpact());
        entity.setTechnologies(dto.getTechnologies());
        entity.setExternalContributionId(dto.getExternalContributionId());
        entity.setContributionDate(dto.getContributionDate() != null
                ? dto.getContributionDate() : java.time.LocalDate.now());
    }
}
