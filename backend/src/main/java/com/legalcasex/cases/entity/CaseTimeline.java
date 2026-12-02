package com.legalcasex.cases.entity;

import com.legalcasex.common.BaseEntity;
import com.legalcasex.users.entity.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "case_timeline")
@Getter
@Setter
@NoArgsConstructor
public class CaseTimeline extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "case_id", nullable = false)
    private LegalCase legalCase;

    @Column(nullable = false, length = 80)
    private String action;

    @Column(length = 2000)
    private String description;

    @Column(name = "actor_name", length = 150)
    private String actorName;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "actor_id")
    private User actor;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt = Instant.now();
}
