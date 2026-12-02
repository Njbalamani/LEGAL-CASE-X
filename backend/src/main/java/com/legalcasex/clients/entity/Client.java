package com.legalcasex.clients.entity;

import com.legalcasex.common.BaseEntity;
import com.legalcasex.common.enums.Enums.ClientStatus;
import com.legalcasex.common.enums.Enums.ClientType;
import com.legalcasex.lawyers.entity.Lawyer;
import com.legalcasex.users.entity.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Entity
@Table(name = "clients", uniqueConstraints = {
        @UniqueConstraint(name = "uk_clients_code", columnNames = "client_code"),
        @UniqueConstraint(name = "uk_clients_user", columnNames = "user_id")
})
@Getter
@Setter
@NoArgsConstructor
public class Client extends BaseEntity {

    @Column(name = "client_code", nullable = false, length = 30)
    private String clientCode;

    @Enumerated(EnumType.STRING)
    @Column(name = "client_type", nullable = false, length = 20)
    private ClientType type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ClientStatus status = ClientStatus.ACTIVE;

    @Column(nullable = false, length = 180)
    private String name;

    @Column(name = "contact_person", length = 150)
    private String contactPerson;

    @Column(nullable = false, length = 160)
    private String email;

    @Column(length = 40)
    private String phone;

    @Column(name = "alternate_phone", length = 40)
    private String alternatePhone;

    @Column(name = "address_line1", length = 200)
    private String addressLine1;

    @Column(name = "address_line2", length = 200)
    private String addressLine2;

    @Column(length = 100)
    private String city;

    @Column(length = 100)
    private String state;

    @Column(name = "postal_code", length = 20)
    private String postalCode;

    @Column(length = 100)
    private String country = "India";

    @Column(name = "tax_id", length = 40)
    private String taxId;

    @Column(length = 1000)
    private String notes;

    @Column(name = "onboarded_date")
    private LocalDate onboardedDate;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assigned_lawyer_id")
    private Lawyer assignedLawyer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    private User createdBy;
}
