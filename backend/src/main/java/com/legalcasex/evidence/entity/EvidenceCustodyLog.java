package com.legalcasex.evidence.entity;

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
@Table(name = "evidence_custody_logs")
@Getter
@Setter
@NoArgsConstructor
public class EvidenceCustodyLog extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "evidence_id", nullable = false)
    private Evidence evidence;

    @Column(nullable = false, length = 60)
    private String action;

    @Column(length = 2000)
    private String notes;

    @Column(name = "ip_address", length = 60)
    private String ipAddress;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "actor_id")
    private User actor;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt = Instant.now();
}
