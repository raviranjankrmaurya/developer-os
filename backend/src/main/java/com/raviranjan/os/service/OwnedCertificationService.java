package com.raviranjan.os.service;

import com.raviranjan.os.dto.career.CertificationDto;

import java.util.List;
import java.util.UUID;

/** A portfolio owner's own certifications. Every method is scoped by owner id. */
public interface OwnedCertificationService {

    List<CertificationDto> list(UUID ownerId);

    CertificationDto create(UUID ownerId, CertificationDto request);

    CertificationDto update(UUID ownerId, UUID id, CertificationDto request);

    void delete(UUID ownerId, UUID id);
}
