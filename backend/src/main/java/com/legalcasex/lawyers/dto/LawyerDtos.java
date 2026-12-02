package com.legalcasex.lawyers.dto;

import com.legalcasex.common.enums.Enums.AvailabilityStatus;
import com.legalcasex.lawyers.entity.Lawyer;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.Set;

public final class LawyerDtos {

    private LawyerDtos() {
    }

    public record LawyerRequest(
            Long userId,
            @Size(max = 150) String fullName,
            @Email String email,
            @Size(min = 8, max = 100) String password,
            @Size(max = 40) String phone,
            @NotBlank @Size(max = 40) String barNumber,
            Set<String> specializations,
            @Min(0) Integer yearsExperience,
            BigDecimal hourlyRate,
            @Size(max = 2000) String bio,
            AvailabilityStatus availability,
            @Min(1) Integer maxActiveCases,
            @Size(max = 150) String officeLocation,
            LocalDate joinedDate
    ) {
    }

    public record LawyerResponse(
            Long id, Long userId, String fullName, String email, String phone,
            String barNumber, Set<String> specializations, int yearsExperience,
            BigDecimal hourlyRate, String bio, AvailabilityStatus availability,
            int maxActiveCases, String officeLocation, LocalDate joinedDate, long activeCases,
            int utilizationPercent
    ) {
        public static LawyerResponse from(Lawyer lawyer, long activeCases) {
            int max = Math.max(lawyer.getMaxActiveCases(), 1);
            int utilization = (int) Math.round(Math.min(100.0, (activeCases * 100.0) / max));
            return new LawyerResponse(lawyer.getId(), lawyer.getUser().getId(),
                    lawyer.getUser().getFullName(), lawyer.getUser().getEmail(),
                    lawyer.getUser().getPhone(), lawyer.getBarNumber(),
                    new LinkedHashSet<>(lawyer.getSpecializations()), lawyer.getYearsExperience(),
                    lawyer.getHourlyRate(), lawyer.getBio(), lawyer.getAvailability(),
                    lawyer.getMaxActiveCases(), lawyer.getOfficeLocation(), lawyer.getJoinedDate(),
                    activeCases, utilization);
        }
    }

    public record AvailabilityRequest(AvailabilityStatus availability) {
    }
}
