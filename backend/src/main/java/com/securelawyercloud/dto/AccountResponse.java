package com.securelawyercloud.dto;

import com.securelawyercloud.entity.Role;
import com.securelawyercloud.entity.VerificationStatus;

public record AccountResponse(String userId, String profileId, String fullName,
                              String email, Role role, VerificationStatus verificationStatus) { }
