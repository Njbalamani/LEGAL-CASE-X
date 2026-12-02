package com.legalcasex.courts.entity;

import com.legalcasex.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "courts", uniqueConstraints = {
        @UniqueConstraint(name = "uk_courts_code", columnNames = "court_code")
})
@Getter
@Setter
@NoArgsConstructor
public class Court extends BaseEntity {

    @Column(name = "court_code", nullable = false, length = 30)
    private String courtCode;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(name = "court_type", nullable = false, length = 80)
    private String courtType;

    @Column(length = 200)
    private String jurisdiction;

    @Column(length = 300)
    private String address;

    @Column(length = 100)
    private String city;

    @Column(length = 100)
    private String state;

    @Column(name = "contact_number", length = 50)
    private String contactNumber;

    @Column(name = "judge_name", length = 150)
    private String judgeName;

    @Column(nullable = false)
    private boolean active = true;
}
