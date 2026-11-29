package com.securelawyercloud.dto;
import java.time.Instant;
public record ReviewResponse(String id,int rating,String comment,Instant createdAt) { }
