package com.securelawyercloud.dto;
import java.math.BigDecimal;

/** Only professional/public profile information. Never contact credentials or user IDs. */
public record LawyerProfileResponse(String id,String fullName,String specialization,int yearsOfExperience,
    String address,String city,String state,String languages,String education,String professionalExperience,
    String biography,String barRegistrationNumber,String consultationType,BigDecimal consultationFee,
    String verificationStatus,boolean available,Double averageRating,long reviewCount,boolean hasPhoto,long version) { }
