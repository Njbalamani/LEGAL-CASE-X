package com.legalcasex.common.enums;

public final class Enums {

    private Enums() {
    }

    public enum Role {
        SUPER_ADMIN, FIRM_ADMIN, ADVOCATE, LEGAL_ASSISTANT, CLIENT, FINANCE_OFFICER
    }

    public enum ClientType {
        INDIVIDUAL, CORPORATE
    }

    public enum ClientStatus {
        ACTIVE, INACTIVE, ARCHIVED
    }

    public enum CaseCategory {
        CIVIL, CRIMINAL, CORPORATE, FAMILY, LABOR, PROPERTY, TAX, INTELLECTUAL_PROPERTY, OTHER
    }

    public enum CaseType {
        LITIGATION, ARBITRATION, ADVISORY, TRANSACTIONAL
    }

    public enum CaseStatus {
        INTAKE, OPEN, IN_PROGRESS, ON_HOLD, HEARING, JUDGMENT, CLOSED, APPEALED
    }

    public enum CasePriority {
        LOW, MEDIUM, HIGH, CRITICAL
    }

    public enum HearingStatus {
        SCHEDULED, COMPLETED, ADJOURNED, CANCELLED
    }

    public enum DocumentCategory {
        PLEADING, CONTRACT, COURT_ORDER, EVIDENCE, CORRESPONDENCE, INVOICE, OTHER
    }

    public enum DocumentAccessLevel {
        FIRM, CASE_TEAM, PRIVATE
    }

    public enum EvidenceCategory {
        PHYSICAL, DIGITAL, TESTIMONIAL, DOCUMENTARY, EXPERT, OTHER
    }

    public enum EvidenceStatus {
        COLLECTED, SUBMITTED, ADMITTED, REJECTED, RETURNED
    }

    public enum TaskStatus {
        TODO, IN_PROGRESS, BLOCKED, DONE, CANCELLED
    }

    public enum TaskPriority {
        LOW, MEDIUM, HIGH, URGENT
    }

    public enum InvoiceStatus {
        DRAFT, ISSUED, PARTIALLY_PAID, PAID, OVERDUE, VOID
    }

    public enum PaymentMethod {
        CASH, BANK_TRANSFER, CARD, UPI, CHEQUE, SIMULATED
    }

    public enum PaymentStatus {
        PENDING, COMPLETED, FAILED, REFUNDED
    }

    public enum NotificationType {
        HEARING_REMINDER, DEADLINE_ALERT, CASE_UPDATE, TASK_ASSIGNED, INVOICE, MESSAGE, SYSTEM
    }

    public enum NotificationChannel {
        IN_APP, EMAIL, BOTH
    }

    public enum AvailabilityStatus {
        AVAILABLE, BUSY, ON_LEAVE, UNAVAILABLE
    }

    public enum ExpenseCategory {
        COURT_FEES, TRAVEL, FILING, COURIER, EXPERT_FEES, OFFICE, OTHER
    }

    public enum CommunicationChannel {
        EMAIL, PHONE, MEETING, LETTER, PORTAL, OTHER
    }
}
