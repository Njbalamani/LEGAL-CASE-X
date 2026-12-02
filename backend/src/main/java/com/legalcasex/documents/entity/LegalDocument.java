package com.legalcasex.documents.entity;

import com.legalcasex.cases.entity.LegalCase;
import com.legalcasex.clients.entity.Client;
import com.legalcasex.common.BaseEntity;
import com.legalcasex.common.enums.Enums.DocumentAccessLevel;
import com.legalcasex.common.enums.Enums.DocumentCategory;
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

@Entity
@Table(name = "legal_documents")
@Getter
@Setter
@NoArgsConstructor
public class LegalDocument extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "case_id")
    private LegalCase legalCase;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "client_id")
    private Client client;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private DocumentCategory category;

    @Enumerated(EnumType.STRING)
    @Column(name = "access_level", nullable = false, length = 20)
    private DocumentAccessLevel accessLevel = DocumentAccessLevel.CASE_TEAM;

    @Column(name = "file_name", nullable = false, length = 300)
    private String fileName;

    @Column(name = "original_name", nullable = false, length = 300)
    private String originalName;

    @Column(name = "content_type", length = 120)
    private String contentType;

    @Column(name = "size_bytes", nullable = false)
    private long sizeBytes;

    @Column(name = "storage_path", nullable = false, length = 500)
    private String storagePath;

    @Column(length = 64)
    private String checksum;

    @Column(name = "current_version", nullable = false)
    private int currentVersion = 1;

    @Column(length = 2000)
    private String description;

    @Column(nullable = false)
    private boolean deleted = false;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "uploaded_by")
    private User uploadedBy;
}
