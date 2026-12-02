package com.legalcasex.cases.entity;

import com.legalcasex.clients.entity.Client;
import com.legalcasex.common.BaseEntity;
import com.legalcasex.common.enums.Enums.CaseCategory;
import com.legalcasex.common.enums.Enums.CasePriority;
import com.legalcasex.common.enums.Enums.CaseStatus;
import com.legalcasex.common.enums.Enums.CaseType;
import com.legalcasex.courts.entity.Court;
import com.legalcasex.lawyers.entity.Lawyer;
import com.legalcasex.users.entity.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "legal_cases", uniqueConstraints = {
        @UniqueConstraint(name = "uk_cases_number", columnNames = "case_number")
})
@Getter
@Setter
@NoArgsConstructor
public class LegalCase extends BaseEntity {

    @Column(name = "case_number", nullable = false, length = 40)
    private String caseNumber;

    @Column(nullable = false, length = 220)
    private String title;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private CaseCategory category;

    @Enumerated(EnumType.STRING)
    @Column(name = "case_type", nullable = false, length = 30)
    private CaseType type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private CaseStatus status = CaseStatus.INTAKE;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CasePriority priority = CasePriority.MEDIUM;

    @Column(length = 4000)
    private String description;

    @Column(name = "filing_date")
    private LocalDate filingDate;

    @Column(name = "closing_date")
    private LocalDate closingDate;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "client_id", nullable = false)
    private Client client;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "lead_lawyer_id")
    private Lawyer leadLawyer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "court_id")
    private Court court;

    @Column(name = "opposing_party_name", length = 200)
    private String opposingPartyName;

    @Column(name = "opposing_party_contact", length = 200)
    private String opposingPartyContact;

    @Column(name = "opposing_counsel", length = 200)
    private String opposingCounsel;

    @Column(name = "next_hearing_date")
    private LocalDateTime nextHearingDate;

    @Column(length = 2000)
    private String notes;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    private User createdBy;
}
