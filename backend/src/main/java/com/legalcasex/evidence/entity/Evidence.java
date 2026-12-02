package com.legalcasex.evidence.entity;

import com.legalcasex.cases.entity.LegalCase;
import com.legalcasex.common.BaseEntity;
import com.legalcasex.common.enums.Enums.EvidenceCategory;
import com.legalcasex.common.enums.Enums.EvidenceStatus;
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

@Entity
@Table(name = "evidence", uniqueConstraints = {
        @UniqueConstraint(name = "uk_evidence_code", columnNames = "evidence_code")
})
@Getter
@Setter
@NoArgsConstructor
public class Evidence extends BaseEntity {

    @Column(name = "evidence_code", nullable = false, length = 30)
    private String evidenceCode;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "case_id", nullable = false)
    private LegalCase legalCase;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private EvidenceCategory category;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EvidenceStatus status = EvidenceStatus.COLLECTED;

    @Column(nullable = false, length = 250)
    private String title;

    @Column(length = 4000)
    private String description;

    @Column(name = "collected_date")
    private LocalDate collectedDate;

    @Column(name = "submitted_date")
    private LocalDate submittedDate;

    @Column(length = 300)
    private String location;

    @Column(name = "file_name", length = 300)
    private String fileName;

    @Column(name = "original_name", length = 300)
    private String originalName;

    @Column(name = "content_type", length = 120)
    private String contentType;

    @Column(name = "size_bytes")
    private long sizeBytes;

    @Column(name = "storage_path", length = 500)
    private String storagePath;

    @Column(length = 64)
    private String checksum;

    @Column(length = 2000)
    private String notes;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "registered_by")
    private User registeredBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "submitted_by")
    private User submittedBy;
}
