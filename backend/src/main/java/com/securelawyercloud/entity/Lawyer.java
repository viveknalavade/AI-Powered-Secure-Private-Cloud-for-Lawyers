package com.securelawyercloud.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;

@Entity
@Table(name = "lawyers")
public class Lawyer extends AccountProfile {
    @NotBlank @Size(max = 100)
    @Column(name = "bar_registration_number", nullable = false, unique = true, length = 100)
    private String barRegistrationNumber;

    @NotBlank @Size(max = 100) @Column(nullable = false, length = 100)
    private String specialization;

    @Min(0) @Max(80) @Column(name = "years_of_experience", nullable = false)
    private int yearsOfExperience;

    @Size(max = 500) @Column(name = "profile_image_path", length = 500)
    private String profileImagePath;
    @Size(max = 500) @Column(length = 500)
    private String address;
    @Size(max = 100) @Column(length = 100)
    private String city;
    @Size(max = 100) @Column(length = 100)
    private String state;
    @Size(max = 500) @Column(length = 500)
    private String languages;
    @Size(max = 2000) @Column(length = 2000)
    private String education;
    @Size(max = 4000) @Column(name = "professional_experience", length = 4000)
    private String professionalExperience;
    @Size(max = 2000) @Column(length = 2000)
    private String biography;

    @NotNull @Enumerated(EnumType.STRING)
    @Column(name = "consultation_type", nullable = false, length = 10)
    private ConsultationType consultationType = ConsultationType.BOTH;

    @NotNull @Enumerated(EnumType.STRING)
    @Column(name = "verification_status", nullable = false, length = 25)
    private VerificationStatus verificationStatus = VerificationStatus.PENDING_VERIFICATION;

    @Column(nullable = false)
    private boolean available = false;

    @DecimalMin("0.00") @Digits(integer = 8, fraction = 2)
    @Column(name = "consultation_fee", precision = 10, scale = 2)
    private BigDecimal consultationFee;

    @Lob @Basic(fetch = FetchType.LAZY)
    @Column(name = "profile_photo", columnDefinition = "MEDIUMBLOB")
    private byte[] profilePhoto;

    protected Lawyer() { }
    public Lawyer(User user, String barRegistrationNumber, String specialization, int yearsOfExperience) {
        super(user, Role.LAWYER);
        this.barRegistrationNumber = barRegistrationNumber == null ? null : barRegistrationNumber.strip();
        this.specialization = specialization;
        this.yearsOfExperience = yearsOfExperience;
    }

    public void updateProfessionalDetails(String biography, String education, String experience, String languages) {
        this.biography = biography;
        this.education = education;
        this.professionalExperience = experience;
        this.languages = languages;
    }
    public void updateAddress(String address, String city, String state) {
        this.address = address; this.city = city; this.state = state;
    }
    public void updateConsultation(ConsultationType type, BigDecimal fee, boolean available) {
        this.consultationType = type; this.consultationFee = fee; this.available = available;
    }
    public void setProfileImagePath(String path) { this.profileImagePath = path; }
    public void updatePractice(String specialization, int yearsOfExperience) {
        this.specialization = specialization; this.yearsOfExperience = yearsOfExperience;
    }
    public void setVerificationStatus(VerificationStatus status) { this.verificationStatus = status; }
    public void setProfilePhoto(byte[] photo) { this.profilePhoto = photo; }
    public byte[] getProfilePhoto() { return profilePhoto; }
    public String getBarRegistrationNumber() { return barRegistrationNumber; }
    public String getSpecialization() { return specialization; }
    public int getYearsOfExperience() { return yearsOfExperience; }
    public String getProfileImagePath() { return profileImagePath; }
    public String getAddress() { return address; }
    public String getCity() { return city; }
    public String getState() { return state; }
    public String getLanguages() { return languages; }
    public String getEducation() { return education; }
    public String getProfessionalExperience() { return professionalExperience; }
    public String getBiography() { return biography; }
    public ConsultationType getConsultationType() { return consultationType; }
    public VerificationStatus getVerificationStatus() { return verificationStatus; }
    public boolean isAvailable() { return available; }
    public BigDecimal getConsultationFee() { return consultationFee; }
}
