package com.raviranjan.os.service.impl;

import com.raviranjan.os.domain.entity.Education;
import com.raviranjan.os.dto.career.EducationDto;
import com.raviranjan.os.exception.BadRequestException;
import com.raviranjan.os.mapper.CareerMapper;
import com.raviranjan.os.repository.EducationRepository;
import com.raviranjan.os.service.OwnedEducationService;
import com.raviranjan.os.service.OwnedContentSupport;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
public class OwnedEducationServiceImpl implements OwnedEducationService {

    private final EducationRepository repository;
    private final CareerMapper mapper;
    private final OwnedContentSupport support;

    public OwnedEducationServiceImpl(EducationRepository repository, CareerMapper mapper, OwnedContentSupport support) {
        this.repository = repository;
        this.mapper = mapper;
        this.support = support;
    }

    @Override
    @Transactional(readOnly = true)
    public List<EducationDto> list(UUID ownerId) {
        return repository.findByUserIdOrderByDisplayOrderAsc(ownerId).stream().map(mapper::toDto).toList();
    }

    @Override
    @Transactional
    public EducationDto create(UUID ownerId, EducationDto request) {
        Education entity = new Education();
        entity.setUser(support.requireOwner(ownerId));
        apply(entity, request);
        return mapper.toDto(repository.save(entity));
    }

    @Override
    @Transactional
    public EducationDto update(UUID ownerId, UUID id, EducationDto request) {
        Education entity = repository.findByIdAndUserId(id, ownerId)
                .orElseThrow(() -> support.notFound("Education", id));
        apply(entity, request);
        return mapper.toDto(repository.save(entity));
    }

    @Override
    @Transactional
    public void delete(UUID ownerId, UUID id) {
        repository.delete(repository.findByIdAndUserId(id, ownerId)
                .orElseThrow(() -> support.notFound("Education", id)));
    }

    private void apply(Education entity, EducationDto dto) {
        if (dto == null || support.isBlank(dto.getInstitution()) || support.isBlank(dto.getDegree())
                || support.isBlank(dto.getField())) {
            throw new BadRequestException("Institution, degree and field are required");
        }
        entity.setInstitution(dto.getInstitution().trim());
        entity.setDegree(dto.getDegree().trim());
        entity.setField(dto.getField().trim());
        entity.setStartDate(dto.getStartDate() != null ? dto.getStartDate() : LocalDate.now());
        entity.setEndDate(dto.getEndDate());
        entity.setGrade(dto.getGrade());
        entity.setDescription(dto.getDescription());
        entity.setDisplayOrder(dto.getDisplayOrder());
    }
}
