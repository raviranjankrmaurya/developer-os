package com.raviranjan.os.service;

import com.raviranjan.os.dto.writing.OwnedArticleDto;

import java.util.List;
import java.util.UUID;

/** A portfolio owner's own articles. Every method is scoped by owner id. */
public interface OwnedArticleService {

    List<OwnedArticleDto> list(UUID ownerId);

    OwnedArticleDto create(UUID ownerId, OwnedArticleDto request);

    OwnedArticleDto update(UUID ownerId, UUID id, OwnedArticleDto request);

    void delete(UUID ownerId, UUID id);
}
