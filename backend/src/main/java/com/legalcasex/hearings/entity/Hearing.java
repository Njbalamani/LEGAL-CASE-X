package com.legalcasex.hearings.entity;

import com.legalcasex.cases.entity.LegalCase;
import com.legalcasex.common.BaseEntity;
import com.legalcasex.common.enums.Enums.HearingStatus;
import com.legalcasex.courts.entity.Court;
import com.legalcasex.users.entity.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "hearings")
@Getter
@Setter
@NoArgsConstructor
public class Hearing extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "case_id", nullable = false)
    private LegalCase legalCase;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "court_id")
    private Court court;

    @Column(name = "hearing_date", nullable = false)
    private LocalDateTime hearingDate;

    @Column(nullable = false, length = 250)
    private String purpose;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private HearingStatus status = HearingStatus.SCHEDULED;

    @Column(length = 4000)
    private String outcome;

    @Column(name = "next_hearing_date")
    private LocalDateTime nextHearingDate;

    @Column(name = "reminder_sent", nullable = false)
    private boolean reminderSent = false;

    @Column(length = 2000)
    private String notes;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    private User createdBy;
}
