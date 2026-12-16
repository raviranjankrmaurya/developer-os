package com.raviranjan.os.dto.portfolio;

import com.raviranjan.os.dto.career.AchievementDto;
import com.raviranjan.os.dto.career.CertificationDto;
import com.raviranjan.os.dto.career.EducationDto;
import com.raviranjan.os.dto.career.ExperienceDto;
import com.raviranjan.os.dto.profile.SocialLinkDto;
import com.raviranjan.os.dto.skill.SkillDto;

import java.time.Instant;
import java.util.List;

/**
 * Everything a public portfolio page needs, in one object.
 *
 * <p>Built from the owner's content at publish time and stored as JSON, so the published page is a
 * fixed snapshot: editing a draft changes nothing a visitor can see.</p>
 */
public class PortfolioSnapshotDto {

    private String username;
    private String displayName;
    private String fullName;
    private String headline;
    private String bio;
    private String avatarUrl;
    private String location;
    private String contactEmail;
    private String resumeUrl;
    private String currentFocus;
    private boolean availableForHire;
    private List<SocialLinkDto> socialLinks;
    private List<PublishedProjectDto> projects;
    private List<ExperienceDto> experiences;
    private List<EducationDto> education;
    private List<SkillDto> skills;
    private List<AchievementDto> achievements;
    private List<CertificationDto> certifications;
    private String templateSlug;
    private Instant generatedAt;
    private int version;

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getDisplayName() { return displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getHeadline() { return headline; }
    public void setHeadline(String headline) { this.headline = headline; }

    public String getBio() { return bio; }
    public void setBio(String bio) { this.bio = bio; }

    public String getAvatarUrl() { return avatarUrl; }
    public void setAvatarUrl(String avatarUrl) { this.avatarUrl = avatarUrl; }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }

    public String getContactEmail() { return contactEmail; }
    public void setContactEmail(String contactEmail) { this.contactEmail = contactEmail; }

    public String getResumeUrl() { return resumeUrl; }
    public void setResumeUrl(String resumeUrl) { this.resumeUrl = resumeUrl; }

    public String getCurrentFocus() { return currentFocus; }
    public void setCurrentFocus(String currentFocus) { this.currentFocus = currentFocus; }

    public boolean isAvailableForHire() { return availableForHire; }
    public void setAvailableForHire(boolean availableForHire) { this.availableForHire = availableForHire; }

    public List<SocialLinkDto> getSocialLinks() { return socialLinks; }
    public void setSocialLinks(List<SocialLinkDto> socialLinks) { this.socialLinks = socialLinks; }

    public List<PublishedProjectDto> getProjects() { return projects; }
    public void setProjects(List<PublishedProjectDto> projects) { this.projects = projects; }

    public List<ExperienceDto> getExperiences() { return experiences; }
    public void setExperiences(List<ExperienceDto> experiences) { this.experiences = experiences; }

    public List<EducationDto> getEducation() { return education; }
    public void setEducation(List<EducationDto> education) { this.education = education; }

    public List<SkillDto> getSkills() { return skills; }
    public void setSkills(List<SkillDto> skills) { this.skills = skills; }

    public List<AchievementDto> getAchievements() { return achievements; }
    public void setAchievements(List<AchievementDto> achievements) { this.achievements = achievements; }

    public List<CertificationDto> getCertifications() { return certifications; }
    public void setCertifications(List<CertificationDto> certifications) { this.certifications = certifications; }

    public String getTemplateSlug() { return templateSlug; }
    public void setTemplateSlug(String templateSlug) { this.templateSlug = templateSlug; }

    public Instant getGeneratedAt() { return generatedAt; }
    public void setGeneratedAt(Instant generatedAt) { this.generatedAt = generatedAt; }

    public int getVersion() { return version; }
    public void setVersion(int version) { this.version = version; }
}
