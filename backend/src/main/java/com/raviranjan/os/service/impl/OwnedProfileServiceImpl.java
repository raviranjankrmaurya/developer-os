package com.raviranjan.os.service.impl;

import com.raviranjan.os.domain.entity.Profile;
import com.raviranjan.os.domain.entity.SocialLink;
import com.raviranjan.os.domain.entity.User;
import com.raviranjan.os.dto.profile.ProfileDto;
import com.raviranjan.os.dto.profile.SocialLinkDto;
import com.raviranjan.os.exception.BadRequestException;
import com.raviranjan.os.mapper.ProfileMapper;
import com.raviranjan.os.repository.ProfileRepository;
import com.raviranjan.os.service.OwnedContentSupport;
import com.raviranjan.os.service.OwnedProfileService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class OwnedProfileServiceImpl implements OwnedProfileService {

    private final ProfileRepository repository;
    private final ProfileMapper mapper;
    private final OwnedContentSupport support;

    public OwnedProfileServiceImpl(ProfileRepository repository, ProfileMapper mapper, OwnedContentSupport support) {
        this.repository = repository;
        this.mapper = mapper;
        this.support = support;
    }

    @Override
    @Transactional
    public ProfileDto get(UUID ownerId) {
        return mapper.toDto(requireProfile(ownerId));
    }

    @Override
    @Transactional
    public ProfileDto update(UUID ownerId, ProfileDto request) {
        if (request == null) {
            throw new BadRequestException("Profile body is required");
        }
        if (support.isBlank(request.getFullName())) {
            throw new BadRequestException("Full name is required");
        }
        if (support.isBlank(request.getHeadline())) {
            throw new BadRequestException("Professional headline is required");
        }
        if (support.isBlank(request.getBio())) {
            throw new BadRequestException("Biography is required");
        }
        Profile profile = requireProfile(ownerId);
        profile.setFullName(request.getFullName().trim());
        profile.setHeadline(request.getHeadline().trim());
        profile.setBio(request.getBio().trim());
        profile.setAvatarUrl(request.getAvatarUrl());
        profile.setLocation(request.getLocation());
        profile.setEmail(request.getEmail());
        profile.setPhone(request.getPhone());
        profile.setAvailableForHire(request.isAvailableForHire());
        profile.setCurrentFocus(request.getCurrentFocus());
        profile.setResumeUrl(request.getResumeUrl());
        return mapper.toDto(repository.save(profile));
    }

    @Override
    @Transactional
    public List<SocialLinkDto> replaceSocialLinks(UUID ownerId, List<SocialLinkDto> links) {
        Profile profile = requireProfile(ownerId);
        List<SocialLink> current = profile.getSocialLinks();
        if (current == null) {
            current = new ArrayList<>();
            profile.setSocialLinks(current);
        }
        current.clear();
        if (links != null) {
            int order = 0;
            for (SocialLinkDto dto : links) {
                if (dto == null || support.isBlank(dto.getPlatform()) || support.isBlank(dto.getUrl())) {
                    throw new BadRequestException("Every social link needs a platform and a URL");
                }
                SocialLink link = new SocialLink();
                link.setProfile(profile);
                link.setPlatform(dto.getPlatform().trim());
                link.setUrl(dto.getUrl().trim());
                link.setHandle(dto.getHandle());
                link.setIconKey(dto.getIconKey());
                link.setVisible(dto.isVisible());
                link.setDisplayOrder(dto.getDisplayOrder() != 0 ? dto.getDisplayOrder() : order);
                current.add(link);
                order++;
            }
        }
        Profile saved = repository.save(profile);
        return saved.getSocialLinks().stream().map(mapper::toSocialLinkDto).toList();
    }

    /** Creates the owner's profile row on first access so the dashboard never opens on a 404. */
    private Profile requireProfile(UUID ownerId) {
        return repository.findByUserId(ownerId).orElseGet(() -> {
            User owner = support.requireOwner(ownerId);
            Profile profile = new Profile();
            profile.setUser(owner);
            profile.setFullName(support.isBlank(owner.getDisplayName()) ? owner.getUsername() : owner.getDisplayName());
            profile.setHeadline("Portfolio owner");
            profile.setBio("");
            profile.setEmail(owner.getEmail());
            return repository.save(profile);
        });
    }
}
