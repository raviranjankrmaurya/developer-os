package com.raviranjan.os.service.impl;

import com.raviranjan.os.domain.entity.Certification;
import com.raviranjan.os.dto.career.CertificationDto;
import com.raviranjan.os.exception.BadRequestException;
import com.raviranjan.os.mapper.CareerMapper;
import com.raviranjan.os.repository.CertificationRepository;
import com.raviranjan.os.service.OwnedCertificationService;
import com.raviranjan.os.service.OwnedContentSupport;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
public class OwnedCertificationServiceImpl implements OwnedCertificationService {

    private final CertificationRepository repository;
    private final CareerMapper mapper;
    private final OwnedContentSupport support;

    public OwnedCertificationServiceImpl(CertificationRepository repository, CareerMapper mapper, OwnedContentSupport support) {
        this.repository = repository;
        this.mapper = mapper;
        this.support = support;
    }

    @Override
    @Transactional(readOnly = true)
    public List<CertificationDto> list(UUID ownerId) {
        return repository.findByUserIdOrderByDisplayOrderAsc(ownerId).stream().map(mapper::toDto).toList();
    }

    @Override
    @Transactional
    public CertificationDto create(UUID ownerId, CertificationDto request) {
        Certification entity = new Certification();
        entity.setUser(support.requireOwner(ownerId));
        apply(entity, request);
        return mapper.toDto(repository.save(entity));
    }

    @Override
    @Transactional
    public CertificationDto update(UUID ownerId, UUID id, CertificationDto request) {
        Certification entity = repository.findByIdAndUserId(id, ownerId)
                .orElseThrow(() -> support.notFound("Certification", id));
        apply(entity, request);
        return mapper.toDto(repository.save(entity));
    }

    @Override
    @Transactional
    public void delete(UUID ownerId, UUID id) {
        repository.delete(repository.findByIdAndUserId(id, ownerId)
                .orElseThrow(() -> support.notFound("Certification", id)));
    }

    private void apply(Certification entity, CertificationDto dto) {
        if (dto == null || support.isBlank(dto.getTitle()) || support.isBlank(dto.getIssuer())) {
            throw new BadRequestException("Title and issuer are required");
        }
        entity.setTitle(dto.getTitle().trim());
        entity.setIssuer(dto.getIssuer().trim());
        entity.setIssueDate(dto.getIssueDate() != null ? dto.getIssueDate() : LocalDate.now());
        entity.setExpiryDate(dto.getExpiryDate());
        entity.setCredentialId(dto.getCredentialId());
        entity.setCredentialUrl(dto.getCredentialUrl());
        entity.setFeatured(dto.isFeatured());
        entity.setDisplayOrder(dto.getDisplayOrder());
    }
}
