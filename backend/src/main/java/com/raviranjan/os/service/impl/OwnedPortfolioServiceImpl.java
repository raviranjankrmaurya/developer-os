package com.raviranjan.os.service.impl;

import com.raviranjan.os.domain.entity.*;
import com.raviranjan.os.dto.career.*;
import com.raviranjan.os.dto.profile.ProfileDto;
import com.raviranjan.os.dto.profile.SocialLinkDto;
import com.raviranjan.os.dto.skill.SkillDto;
import com.raviranjan.os.exception.BadRequestException;
import com.raviranjan.os.exception.ResourceNotFoundException;
import com.raviranjan.os.mapper.CareerMapper;
import com.raviranjan.os.mapper.ProfileMapper;
import com.raviranjan.os.mapper.SkillMapper;
import com.raviranjan.os.repository.*;
import com.raviranjan.os.service.OwnedPortfolioService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

@Service
public class OwnedPortfolioServiceImpl implements OwnedPortfolioService {

    private final UserRepository userRepository;
    private final ProfileRepository profileRepository;
    private final ExperienceRepository experienceRepository;
    private final EducationRepository educationRepository;
    private final SkillRepository skillRepository;
    private final SkillCategoryRepository skillCategoryRepository;
    private final AchievementRepository achievementRepository;
    private final CertificationRepository certificationRepository;
    private final CareerMapper careerMapper;
    private final SkillMapper skillMapper;
    private final ProfileMapper profileMapper;

    public OwnedPortfolioServiceImpl(UserRepository userRepository,
                                     ProfileRepository profileRepository,
                                     ExperienceRepository experienceRepository,
                                     EducationRepository educationRepository,
                                     SkillRepository skillRepository,
                                     SkillCategoryRepository skillCategoryRepository,
                                     AchievementRepository achievementRepository,
                                     CertificationRepository certificationRepository,
                                     CareerMapper careerMapper,
                                     SkillMapper skillMapper,
                                     ProfileMapper profileMapper) {
        this.userRepository = userRepository;
        this.profileRepository = profileRepository;
        this.experienceRepository = experienceRepository;
        this.educationRepository = educationRepository;
        this.skillRepository = skillRepository;
        this.skillCategoryRepository = skillCategoryRepository;
        this.achievementRepository = achievementRepository;
        this.certificationRepository = certificationRepository;
        this.careerMapper = careerMapper;
        this.skillMapper = skillMapper;
        this.profileMapper = profileMapper;
    }

    // ------------------------------------------------------------------ profile

    @Override
    @Transactional
    public ProfileDto getProfile(UUID ownerId) {
        return profileMapper.toDto(requireProfile(ownerId));
    }

    @Override
    @Transactional
    public ProfileDto updateProfile(UUID ownerId, ProfileDto request) {
        if (request == null) {
            throw new BadRequestException("Profile body is required");
        }
        Profile profile = requireProfile(ownerId);
        if (isBlank(request.getFullName())) {
            throw new BadRequestException("Full name is required");
        }
        if (isBlank(request.getHeadline())) {
            throw new BadRequestException("Professional headline is required");
        }
        if (isBlank(request.getBio())) {
            throw new BadRequestException("Biography is required");
        }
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
        return profileMapper.toDto(profileRepository.save(profile));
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
                if (dto == null || isBlank(dto.getPlatform()) || isBlank(dto.getUrl())) {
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
        Profile saved = profileRepository.save(profile);
        return saved.getSocialLinks().stream().map(profileMapper::toSocialLinkDto).toList();
    }

    /** Creates the owner's profile row on first access so the dashboard never sees a 404. */
    private Profile requireProfile(UUID ownerId) {
        return profileRepository.findByUserId(ownerId).orElseGet(() -> {
            User owner = requireOwner(ownerId);
            Profile profile = new Profile();
            profile.setUser(owner);
            profile.setFullName(isBlank(owner.getDisplayName()) ? owner.getUsername() : owner.getDisplayName());
            profile.setHeadline("Portfolio owner");
            profile.setBio("");
            profile.setEmail(owner.getEmail());
            return profileRepository.save(profile);
        });
    }

    // ------------------------------------------------------------------ experience

    @Override
    @Transactional(readOnly = true)
    public List<ExperienceDto> listExperiences(UUID ownerId) {
        return experienceRepository.findByUserIdOrderByStartDateDesc(ownerId).stream()
                .map(careerMapper::toDto).toList();
    }

    @Override
    @Transactional
    public ExperienceDto createExperience(UUID ownerId, ExperienceDto request) {
        Experience entity = new Experience();
        entity.setUser(requireOwner(ownerId));
        applyExperience(entity, request);
        return careerMapper.toDto(experienceRepository.save(entity));
    }

    @Override
    @Transactional
    public ExperienceDto updateExperience(UUID ownerId, UUID id, ExperienceDto request) {
        Experience entity = experienceRepository.findByIdAndUserId(id, ownerId)
                .orElseThrow(() -> notFound("Experience", id));
        applyExperience(entity, request);
        return careerMapper.toDto(experienceRepository.save(entity));
    }

    @Override
    @Transactional
    public void deleteExperience(UUID ownerId, UUID id) {
        experienceRepository.delete(experienceRepository.findByIdAndUserId(id, ownerId)
                .orElseThrow(() -> notFound("Experience", id)));
    }

    private void applyExperience(Experience entity, ExperienceDto dto) {
        if (dto == null || isBlank(dto.getCompany()) || isBlank(dto.getRole())) {
            throw new BadRequestException("Company and role are required");
        }
        entity.setCompany(dto.getCompany().trim());
        entity.setRole(dto.getRole().trim());
        if (!isBlank(dto.getEmploymentType())) {
            entity.setEmploymentType(dto.getEmploymentType().trim());
        }
        entity.setLocation(dto.getLocation());
        entity.setStartDate(dto.getStartDate() != null ? dto.getStartDate() : LocalDate.now());
        entity.setEndDate(dto.getEndDate());
        entity.setCurrent(dto.isCurrent());
        entity.setDescription(dto.getDescription());
        entity.setResponsibilities(dto.getResponsibilities());
        entity.setTechnologies(dto.getTechnologies());
        entity.setAchievements(dto.getAchievements());
        entity.setOfferLetterUrl(dto.getOfferLetterUrl());
        entity.setCertificateUrl(dto.getCertificateUrl());
        entity.setDisplayOrder(dto.getDisplayOrder());
    }

    // ------------------------------------------------------------------ education

    @Override
    @Transactional(readOnly = true)
    public List<EducationDto> listEducation(UUID ownerId) {
        return educationRepository.findByUserIdOrderByDisplayOrderAsc(ownerId).stream()
                .map(careerMapper::toDto).toList();
    }

    @Override
    @Transactional
    public EducationDto createEducation(UUID ownerId, EducationDto request) {
        Education entity = new Education();
        entity.setUser(requireOwner(ownerId));
        applyEducation(entity, request);
        return careerMapper.toDto(educationRepository.save(entity));
    }

    @Override
    @Transactional
    public EducationDto updateEducation(UUID ownerId, UUID id, EducationDto request) {
        Education entity = educationRepository.findByIdAndUserId(id, ownerId)
                .orElseThrow(() -> notFound("Education", id));
        applyEducation(entity, request);
        return careerMapper.toDto(educationRepository.save(entity));
    }

    @Override
    @Transactional
    public void deleteEducation(UUID ownerId, UUID id) {
        educationRepository.delete(educationRepository.findByIdAndUserId(id, ownerId)
                .orElseThrow(() -> notFound("Education", id)));
    }

    private void applyEducation(Education entity, EducationDto dto) {
        if (dto == null || isBlank(dto.getInstitution()) || isBlank(dto.getDegree()) || isBlank(dto.getField())) {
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

    // ------------------------------------------------------------------ skills

    @Override
    @Transactional(readOnly = true)
    public List<SkillDto> listSkills(UUID ownerId) {
        return skillRepository.findByUserIdOrderByDisplayOrderAsc(ownerId).stream()
                .map(skillMapper::toDto).toList();
    }

    @Override
    @Transactional
    public SkillDto createSkill(UUID ownerId, SkillDto request) {
        if (request == null || isBlank(request.getName())) {
            throw new BadRequestException("Skill name is required");
        }
        skillRepository.findByUserIdAndNameIgnoreCase(ownerId, request.getName().trim())
                .ifPresent(existing -> {
                    throw new BadRequestException("You already have a skill called " + existing.getName());
                });
        Skill entity = new Skill();
        entity.setUser(requireOwner(ownerId));
        applySkill(entity, request);
        return skillMapper.toDto(skillRepository.save(entity));
    }

    @Override
    @Transactional
    public SkillDto updateSkill(UUID ownerId, UUID id, SkillDto request) {
        Skill entity = skillRepository.findByIdAndUserId(id, ownerId)
                .orElseThrow(() -> notFound("Skill", id));
        if (request != null && !isBlank(request.getName())) {
            skillRepository.findByUserIdAndNameIgnoreCase(ownerId, request.getName().trim())
                    .filter(other -> !other.getId().equals(id))
                    .ifPresent(other -> {
                        throw new BadRequestException("You already have a skill called " + other.getName());
                    });
        }
        applySkill(entity, request);
        return skillMapper.toDto(skillRepository.save(entity));
    }

    @Override
    @Transactional
    public void deleteSkill(UUID ownerId, UUID id) {
        skillRepository.delete(skillRepository.findByIdAndUserId(id, ownerId)
                .orElseThrow(() -> notFound("Skill", id)));
    }

    private void applySkill(Skill entity, SkillDto dto) {
        if (dto == null || isBlank(dto.getName())) {
            throw new BadRequestException("Skill name is required");
        }
        entity.setName(dto.getName().trim());
        entity.setDescription(dto.getDescription());
        entity.setIcon(dto.getIcon());
        entity.setProficiency(Math.max(0, Math.min(100, dto.getProficiency())));
        entity.setFeatured(dto.isFeatured());
        entity.setDisplayOrder(dto.getDisplayOrder());
        entity.setYearsExperience(dto.getYearsExperience() != null ? dto.getYearsExperience() : BigDecimal.ZERO);
        if (dto.getCategoryId() != null) {
            SkillCategory category = skillCategoryRepository.findById(dto.getCategoryId())
                    .orElseThrow(() -> notFound("SkillCategory", dto.getCategoryId()));
            entity.setCategory(category);
        } else if (entity.getCategory() == null) {
            // A skill must belong to a category. Categories are curated platform-wide for now, so
            // fall back to a shared default rather than rejecting an otherwise valid skill.
            entity.setCategory(defaultSkillCategory());
        }
    }

    // ------------------------------------------------------------------ achievements

    @Override
    @Transactional(readOnly = true)
    public List<AchievementDto> listAchievements(UUID ownerId) {
        return achievementRepository.findByUserIdOrderByDisplayOrderAsc(ownerId).stream()
                .map(careerMapper::toDto).toList();
    }

    @Override
    @Transactional
    public AchievementDto createAchievement(UUID ownerId, AchievementDto request) {
        Achievement entity = new Achievement();
        entity.setUser(requireOwner(ownerId));
        applyAchievement(entity, request);
        return careerMapper.toDto(achievementRepository.save(entity));
    }

    @Override
    @Transactional
    public AchievementDto updateAchievement(UUID ownerId, UUID id, AchievementDto request) {
        Achievement entity = achievementRepository.findByIdAndUserId(id, ownerId)
                .orElseThrow(() -> notFound("Achievement", id));
        applyAchievement(entity, request);
        return careerMapper.toDto(achievementRepository.save(entity));
    }

    @Override
    @Transactional
    public void deleteAchievement(UUID ownerId, UUID id) {
        achievementRepository.delete(achievementRepository.findByIdAndUserId(id, ownerId)
                .orElseThrow(() -> notFound("Achievement", id)));
    }

    private void applyAchievement(Achievement entity, AchievementDto dto) {
        if (dto == null || isBlank(dto.getTitle()) || isBlank(dto.getOrganization())) {
            throw new BadRequestException("Title and issuer are required");
        }
        entity.setTitle(dto.getTitle().trim());
        entity.setCategory(dto.getCategory());
        entity.setOrganization(dto.getOrganization().trim());
        entity.setDate(dto.getDate() != null ? dto.getDate() : LocalDate.now());
        entity.setDescription(dto.getDescription());
        entity.setProofUrl(dto.getProofUrl());
        entity.setCertificate(dto.getCertificate());
        entity.setFeatured(dto.isFeatured());
        entity.setDisplayOrder(dto.getDisplayOrder());
    }

    // ------------------------------------------------------------------ certifications

    @Override
    @Transactional(readOnly = true)
    public List<CertificationDto> listCertifications(UUID ownerId) {
        return certificationRepository.findByUserIdOrderByDisplayOrderAsc(ownerId).stream()
                .map(careerMapper::toDto).toList();
    }

    @Override
    @Transactional
    public CertificationDto createCertification(UUID ownerId, CertificationDto request) {
        Certification entity = new Certification();
        entity.setUser(requireOwner(ownerId));
        applyCertification(entity, request);
        return careerMapper.toDto(certificationRepository.save(entity));
    }

    @Override
    @Transactional
    public CertificationDto updateCertification(UUID ownerId, UUID id, CertificationDto request) {
        Certification entity = certificationRepository.findByIdAndUserId(id, ownerId)
                .orElseThrow(() -> notFound("Certification", id));
        applyCertification(entity, request);
        return careerMapper.toDto(certificationRepository.save(entity));
    }

    @Override
    @Transactional
    public void deleteCertification(UUID ownerId, UUID id) {
        certificationRepository.delete(certificationRepository.findByIdAndUserId(id, ownerId)
                .orElseThrow(() -> notFound("Certification", id)));
    }

    private void applyCertification(Certification entity, CertificationDto dto) {
        if (dto == null || isBlank(dto.getTitle()) || isBlank(dto.getIssuer())) {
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

    // ------------------------------------------------------------------ internals

    private SkillCategory defaultSkillCategory() {
        return skillCategoryRepository.findBySlug("general").orElseGet(() -> {
            SkillCategory category = new SkillCategory();
            category.setName("General");
            category.setSlug("general");
            category.setDescription("Skills without a more specific category");
            category.setDisplayOrder(999);
            return skillCategoryRepository.save(category);
        });
    }

    private User requireOwner(UUID ownerId) {
        return userRepository.findByIdAndDeletedAtIsNull(ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", ownerId));
    }

    private ResourceNotFoundException notFound(String entity, UUID id) {
        return new ResourceNotFoundException(entity, "id", id);
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
