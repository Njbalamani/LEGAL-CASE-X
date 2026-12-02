package com.legalcasex.courts.dto;

import com.legalcasex.courts.entity.Court;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class CourtDtos {

    private CourtDtos() {
    }

    public record CourtRequest(
            @NotBlank @Size(max = 200) String name,
            @NotBlank @Size(max = 80) String courtType,
            @Size(max = 200) String jurisdiction,
            @Size(max = 300) String address,
            @Size(max = 100) String city,
            @Size(max = 100) String state,
            @Size(max = 50) String contactNumber,
            @Size(max = 150) String judgeName,
            Boolean active
    ) {
    }

    public record CourtResponse(Long id, String courtCode, String name, String courtType,
                                String jurisdiction, String address, String city, String state,
                                String contactNumber, String judgeName, boolean active) {
        public static CourtResponse from(Court court) {
            return new CourtResponse(court.getId(), court.getCourtCode(), court.getName(),
                    court.getCourtType(), court.getJurisdiction(), court.getAddress(), court.getCity(),
                    court.getState(), court.getContactNumber(), court.getJudgeName(), court.isActive());
        }
    }
}
