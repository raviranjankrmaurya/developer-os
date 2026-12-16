package com.raviranjan.os.service;

import com.raviranjan.os.dto.career.*;
import com.raviranjan.os.dto.profile.ProfileDto;
import com.raviranjan.os.dto.profile.SocialLinkDto;
import com.raviranjan.os.dto.skill.SkillDto;

import java.util.List;
import java.util.UUID;

/**
 * A portfolio owner's own profile content. Every method takes the owner id resolved from the
 * authenticated principal; nothing here accepts an owner id from the caller.
 */
public interface OwnedPortfolioService {

    ProfileDto getProfile(UUID ownerId);

    ProfileDto updateProfile(UUID ownerId, ProfileDto request);

    List<SocialLinkDto> replaceSocialLinks(UUID ownerId, List<SocialLinkDto> links);

    List<ExperienceDto> listExperiences(UUID ownerId);

    ExperienceDto createExperience(UUID ownerId, ExperienceDto request);

    ExperienceDto updateExperience(UUID ownerId, UUID id, ExperienceDto request);

    void deleteExperience(UUID ownerId, UUID id);

    List<EducationDto> listEducation(UUID ownerId);

    EducationDto createEducation(UUID ownerId, EducationDto request);

    EducationDto updateEducation(UUID ownerId, UUID id, EducationDto request);

    void deleteEducation(UUID ownerId, UUID id);

    List<SkillDto> listSkills(UUID ownerId);

    SkillDto createSkill(UUID ownerId, SkillDto request);

    SkillDto updateSkill(UUID ownerId, UUID id, SkillDto request);

    void deleteSkill(UUID ownerId, UUID id);

    List<AchievementDto> listAchievements(UUID ownerId);

    AchievementDto createAchievement(UUID ownerId, AchievementDto request);

    AchievementDto updateAchievement(UUID ownerId, UUID id, AchievementDto request);

    void deleteAchievement(UUID ownerId, UUID id);

    List<CertificationDto> listCertifications(UUID ownerId);

    CertificationDto createCertification(UUID ownerId, CertificationDto request);

    CertificationDto updateCertification(UUID ownerId, UUID id, CertificationDto request);

    void deleteCertification(UUID ownerId, UUID id);
}
