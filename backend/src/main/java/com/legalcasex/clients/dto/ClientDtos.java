package com.legalcasex.clients.dto;

import com.legalcasex.clients.entity.Client;
import com.legalcasex.clients.entity.CommunicationLog;
import com.legalcasex.common.enums.Enums.ClientStatus;
import com.legalcasex.common.enums.Enums.ClientType;
import com.legalcasex.common.enums.Enums.CommunicationChannel;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalDate;

public final class ClientDtos {

    private ClientDtos() {
    }

    public record ClientRequest(
            @NotNull ClientType type,
            @NotBlank @Size(max = 180) String name,
            @Size(max = 150) String contactPerson,
            @NotBlank @Email String email,
            @Size(max = 40) String phone,
            @Size(max = 40) String alternatePhone,
            @Size(max = 200) String addressLine1,
            @Size(max = 200) String addressLine2,
            @Size(max = 100) String city,
            @Size(max = 100) String state,
            @Size(max = 20) String postalCode,
            @Size(max = 100) String country,
            @Size(max = 40) String taxId,
            @Size(max = 1000) String notes,
            ClientStatus status,
            Long assignedLawyerId
    ) {
    }

    public record ClientResponse(
            Long id, String clientCode, ClientType type, ClientStatus status,
            String name, String contactPerson, String email, String phone, String alternatePhone,
            String addressLine1, String addressLine2, String city, String state,
            String postalCode, String country, String taxId, String notes,
            LocalDate onboardedDate, Long userId, Long assignedLawyerId, String assignedLawyerName,
            long totalCases, long activeCases, Instant createdAt
    ) {
        public static ClientResponse from(Client client, long totalCases, long activeCases) {
            return new ClientResponse(
                    client.getId(), client.getClientCode(), client.getType(), client.getStatus(),
                    client.getName(), client.getContactPerson(), client.getEmail(), client.getPhone(),
                    client.getAlternatePhone(), client.getAddressLine1(), client.getAddressLine2(),
                    client.getCity(), client.getState(), client.getPostalCode(), client.getCountry(),
                    client.getTaxId(), client.getNotes(), client.getOnboardedDate(),
                    client.getUser() == null ? null : client.getUser().getId(),
                    client.getAssignedLawyer() == null ? null : client.getAssignedLawyer().getId(),
                    client.getAssignedLawyer() == null ? null : client.getAssignedLawyer().getUser().getFullName(),
                    totalCases, activeCases, client.getCreatedAt());
        }
    }

    public record ClientSummary(Long id, String clientCode, String name, ClientType type, String email) {
        public static ClientSummary from(Client client) {
            return new ClientSummary(client.getId(), client.getClientCode(), client.getName(),
                    client.getType(), client.getEmail());
        }
    }

    public record CommunicationRequest(
            @NotNull CommunicationChannel channel,
            @NotBlank @Size(max = 200) String subject,
            @Size(max = 2000) String summary,
            Instant occurredAt
    ) {
    }

    public record CommunicationResponse(Long id, Long clientId, CommunicationChannel channel,
                                        String subject, String summary, Instant occurredAt,
                                        String recordedByName) {
        public static CommunicationResponse from(CommunicationLog log) {
            return new CommunicationResponse(log.getId(), log.getClient().getId(), log.getChannel(),
                    log.getSubject(), log.getSummary(), log.getOccurredAt(),
                    log.getRecordedBy() == null ? null : log.getRecordedBy().getFullName());
        }
    }
}
