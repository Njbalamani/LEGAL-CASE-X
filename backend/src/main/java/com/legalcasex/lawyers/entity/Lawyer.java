package com.legalcasex.lawyers.entity;

import com.legalcasex.common.BaseEntity;
import com.legalcasex.common.enums.Enums.AvailabilityStatus;
import com.legalcasex.users.entity.User;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.Set;

@Entity
@Table(name = "lawyers", uniqueConstraints = {
        @UniqueConstraint(name = "uk_lawyers_bar_number", columnNames = "bar_number"),
        @UniqueConstraint(name = "uk_lawyers_user", columnNames = "user_id")
})
@Getter
@Setter
@NoArgsConstructor
public class Lawyer extends BaseEntity {

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "bar_number", nullable = false, length = 40)
    private String barNumber;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "lawyer_specializations", joinColumns = @JoinColumn(name = "lawyer_id"))
    @Column(name = "specialization", length = 80)
    private Set<String> specializations = new LinkedHashSet<>();

    @Column(name = "years_experience", nullable = false)
    private int yearsExperience;

    @Column(name = "hourly_rate", precision = 12, scale = 2)
    private BigDecimal hourlyRate = BigDecimal.ZERO;

    @Column(length = 2000)
    private String bio;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AvailabilityStatus availability = AvailabilityStatus.AVAILABLE;

    @Column(name = "max_active_cases", nullable = false)
    private int maxActiveCases = 15;

    @Column(length = 150)
    private String officeLocation;

    @Column(name = "joined_date")
    private LocalDate joinedDate;
}
