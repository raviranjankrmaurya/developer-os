package com.raviranjan.os.service;

import com.raviranjan.os.dto.portfolio.TemplateDto;

import java.util.List;
import java.util.UUID;

public interface TemplateService {

    List<TemplateDto> availableTemplates();

    String currentSlug(UUID ownerId);

    String select(UUID ownerId, String slug);
}
