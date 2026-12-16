package com.raviranjan.os.service;

import com.raviranjan.os.dto.profile.ProfileDto;
import com.raviranjan.os.dto.profile.SocialLinkDto;

import java.util.List;
import java.util.UUID;

/** A portfolio owner's own profile and social links. */
public interface OwnedProfileService {

    ProfileDto get(UUID ownerId);

    ProfileDto update(UUID ownerId, ProfileDto request);

    List<SocialLinkDto> replaceSocialLinks(UUID ownerId, List<SocialLinkDto> links);
}
