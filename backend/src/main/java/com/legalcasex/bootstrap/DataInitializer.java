package com.legalcasex.bootstrap;

import com.legalcasex.audit.entity.AuditLog;
import com.legalcasex.audit.entity.LoginHistory;
import com.legalcasex.audit.repository.AuditLogRepository;
import com.legalcasex.audit.repository.LoginHistoryRepository;
import com.legalcasex.billing.entity.Expense;
import com.legalcasex.billing.entity.Invoice;
import com.legalcasex.billing.entity.InvoiceLineItem;
import com.legalcasex.billing.repository.ExpenseRepository;
import com.legalcasex.billing.repository.InvoiceRepository;
import com.legalcasex.cases.entity.CaseTimeline;
import com.legalcasex.cases.entity.LegalCase;
import com.legalcasex.cases.repository.CaseRepository;
import com.legalcasex.cases.repository.CaseTimelineRepository;
import com.legalcasex.clients.entity.Client;
import com.legalcasex.clients.entity.CommunicationLog;
import com.legalcasex.clients.repository.ClientRepository;
import com.legalcasex.clients.repository.CommunicationLogRepository;
import com.legalcasex.common.enums.Enums;
import com.legalcasex.common.enums.Enums.AvailabilityStatus;
import com.legalcasex.common.enums.Enums.CaseCategory;
import com.legalcasex.common.enums.Enums.CasePriority;
import com.legalcasex.common.enums.Enums.CaseStatus;
import com.legalcasex.common.enums.Enums.CaseType;
import com.legalcasex.common.enums.Enums.ClientStatus;
import com.legalcasex.common.enums.Enums.ClientType;
import com.legalcasex.common.enums.Enums.CommunicationChannel;
import com.legalcasex.common.enums.Enums.DocumentAccessLevel;
import com.legalcasex.common.enums.Enums.DocumentCategory;
import com.legalcasex.common.enums.Enums.EvidenceCategory;
import com.legalcasex.common.enums.Enums.EvidenceStatus;
import com.legalcasex.common.enums.Enums.ExpenseCategory;
import com.legalcasex.common.enums.Enums.HearingStatus;
import com.legalcasex.common.enums.Enums.InvoiceStatus;
import com.legalcasex.common.enums.Enums.NotificationChannel;
import com.legalcasex.common.enums.Enums.NotificationType;
import com.legalcasex.common.enums.Enums.PaymentMethod;
import com.legalcasex.common.enums.Enums.PaymentStatus;
import com.legalcasex.common.enums.Enums.Role;
import com.legalcasex.common.enums.Enums.TaskPriority;
import com.legalcasex.common.enums.Enums.TaskStatus;
import com.legalcasex.courts.entity.Court;
import com.legalcasex.courts.repository.CourtRepository;
import com.legalcasex.documents.StorageService;
import com.legalcasex.documents.StorageService.StoredFile;
import com.legalcasex.documents.entity.DocumentAccessLog;
import com.legalcasex.documents.entity.DocumentVersion;
import com.legalcasex.documents.entity.LegalDocument;
import com.legalcasex.documents.repository.DocumentAccessLogRepository;
import com.legalcasex.documents.repository.DocumentRepository;
import com.legalcasex.documents.repository.DocumentVersionRepository;
import com.legalcasex.evidence.entity.Evidence;
import com.legalcasex.evidence.entity.EvidenceCustodyLog;
import com.legalcasex.evidence.repository.EvidenceCustodyLogRepository;
import com.legalcasex.evidence.repository.EvidenceRepository;
import com.legalcasex.hearings.entity.Hearing;
import com.legalcasex.hearings.repository.HearingRepository;
import com.legalcasex.lawyers.entity.Lawyer;
import com.legalcasex.lawyers.repository.LawyerRepository;
import com.legalcasex.messaging.entity.Message;
import com.legalcasex.messaging.repository.MessageRepository;
import com.legalcasex.notifications.entity.Notification;
import com.legalcasex.notifications.repository.NotificationRepository;
import com.legalcasex.payments.entity.Payment;
import com.legalcasex.payments.repository.PaymentRepository;
import com.legalcasex.tasks.entity.Task;
import com.legalcasex.tasks.repository.TaskRepository;
import com.legalcasex.users.entity.User;
import com.legalcasex.users.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Component
@ConditionalOnProperty(name = "legalcasex.seed.enabled", havingValue = "true")
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);
    private static final BigDecimal GST_RATE = new BigDecimal("18.00");

    private final UserRepository userRepository;
    private final LawyerRepository lawyerRepository;
    private final ClientRepository clientRepository;
    private final CommunicationLogRepository communicationLogRepository;
    private final CourtRepository courtRepository;
    private final CaseRepository caseRepository;
    private final CaseTimelineRepository caseTimelineRepository;
    private final HearingRepository hearingRepository;
    private final DocumentRepository documentRepository;
    private final DocumentVersionRepository documentVersionRepository;
    private final DocumentAccessLogRepository documentAccessLogRepository;
    private final EvidenceRepository evidenceRepository;
    private final EvidenceCustodyLogRepository evidenceCustodyLogRepository;
    private final TaskRepository taskRepository;
    private final InvoiceRepository invoiceRepository;
    private final ExpenseRepository expenseRepository;
    private final PaymentRepository paymentRepository;
    private final NotificationRepository notificationRepository;
    private final MessageRepository messageRepository;
    private final AuditLogRepository auditLogRepository;
    private final LoginHistoryRepository loginHistoryRepository;
    private final PasswordEncoder passwordEncoder;
    private final StorageService storageService;

    private int caseSequence;
    private int evidenceSequence;
    private int invoiceSequence;
    private int paymentSequence;

    public DataInitializer(UserRepository userRepository,
                           LawyerRepository lawyerRepository,
                           ClientRepository clientRepository,
                           CommunicationLogRepository communicationLogRepository,
                           CourtRepository courtRepository,
                           CaseRepository caseRepository,
                           CaseTimelineRepository caseTimelineRepository,
                           HearingRepository hearingRepository,
                           DocumentRepository documentRepository,
                           DocumentVersionRepository documentVersionRepository,
                           DocumentAccessLogRepository documentAccessLogRepository,
                           EvidenceRepository evidenceRepository,
                           EvidenceCustodyLogRepository evidenceCustodyLogRepository,
                           TaskRepository taskRepository,
                           InvoiceRepository invoiceRepository,
                           ExpenseRepository expenseRepository,
                           PaymentRepository paymentRepository,
                           NotificationRepository notificationRepository,
                           MessageRepository messageRepository,
                           AuditLogRepository auditLogRepository,
                           LoginHistoryRepository loginHistoryRepository,
                           PasswordEncoder passwordEncoder,
                           StorageService storageService) {
        this.userRepository = userRepository;
        this.lawyerRepository = lawyerRepository;
        this.clientRepository = clientRepository;
        this.communicationLogRepository = communicationLogRepository;
        this.courtRepository = courtRepository;
        this.caseRepository = caseRepository;
        this.caseTimelineRepository = caseTimelineRepository;
        this.hearingRepository = hearingRepository;
        this.documentRepository = documentRepository;
        this.documentVersionRepository = documentVersionRepository;
        this.documentAccessLogRepository = documentAccessLogRepository;
        this.evidenceRepository = evidenceRepository;
        this.evidenceCustodyLogRepository = evidenceCustodyLogRepository;
        this.taskRepository = taskRepository;
        this.invoiceRepository = invoiceRepository;
        this.expenseRepository = expenseRepository;
        this.paymentRepository = paymentRepository;
        this.notificationRepository = notificationRepository;
        this.messageRepository = messageRepository;
        this.auditLogRepository = auditLogRepository;
        this.loginHistoryRepository = loginHistoryRepository;
        this.passwordEncoder = passwordEncoder;
        this.storageService = storageService;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.count() > 0) {
            log.info("Synthetic data already present; skipping LegalCaseX seeding");
            return;
        }
        LocalDate today = LocalDate.now();
        LocalDateTime now = LocalDateTime.now();

        User admin = user("admin@legalcasex.com", "Admin@12345", "Aditya Menon",
                Role.SUPER_ADMIN, "Managing Partner", "+91 98100 10001", now.minusHours(2));
        User firmAdmin = user("firmadmin@legalcasex.com", "FirmAdmin@123", "Shalini Bhandari",
                Role.FIRM_ADMIN, "Firm Administrator", "+91 98100 10002", now.minusDays(1));
        User aishaUser = user("aisha.rahman@legalcasex.com", "Advocate@123", "Aisha Rahman",
                Role.ADVOCATE, "Senior Advocate", "+91 98100 10003", now.minusHours(5));
        User rohanUser = user("rohan.mehta@legalcasex.com", "Advocate@123", "Rohan Mehta",
                Role.ADVOCATE, "Advocate", "+91 98100 10004", now.minusDays(2));
        User priyaUser = user("priya.nair@legalcasex.com", "Advocate@123", "Priya Nair",
                Role.ADVOCATE, "Advocate", "+91 98100 10005", now.minusDays(3));
        User vikramUser = user("vikram.desai@legalcasex.com", "Advocate@123", "Vikram Desai",
                Role.ADVOCATE, "Partner - Tax and IP", "+91 98100 10006", now.minusDays(4));
        User nehaUser = user("neha.gupta@legalcasex.com", "Advocate@123", "Neha Gupta",
                Role.ADVOCATE, "Advocate - Employment", "+91 98100 10007", now.minusDays(6));
        User assistant = user("assistant@legalcasex.com", "Assistant@123", "Kabir Joshi",
                Role.LEGAL_ASSISTANT, "Legal Assistant", "+91 98100 10008", now.minusDays(1));
        User finance = user("finance@legalcasex.com", "Finance@123", "Ritika Shah",
                Role.FINANCE_OFFICER, "Finance Officer", "+91 98100 10009", now.minusHours(8));
        User clientRajesh = user("client@legalcasex.com", "Client@123", "Rajesh Sharma",
                Role.CLIENT, "Client", "+91 98200 20001", now.minusDays(2));
        User clientNexus = user("corporate@legalcasex.com", "Corporate@123", "Ananya Iyer",
                Role.CLIENT, "General Counsel - Nexus Technologies", "+91 98200 20002", now.minusDays(5));

        Lawyer aishaCounsel = lawyer(aishaUser, "D/1245/2012", 12, "6500.00",
                "Commercial litigation and international arbitration specialist with cross-border experience.",
                Set.of("Corporate Law", "Arbitration", "Commercial Contracts"), AvailabilityStatus.AVAILABLE,
                18, "New Delhi", today.minusYears(7));
        Lawyer rohanCounsel = lawyer(rohanUser, "D/2310/2015", 9, "4500.00",
                "Criminal defence and civil trial advocate appearing before Delhi district courts and High Court.",
                Set.of("Criminal Law", "Civil Litigation", "Consumer Protection"), AvailabilityStatus.AVAILABLE,
                16, "New Delhi", today.minusYears(6));
        Lawyer priyaCounsel = lawyer(priyaUser, "MH/1874/2017", 7, "3800.00",
                "Family law, property disputes and court-annexed mediation practitioner.",
                Set.of("Family Law", "Property Law", "Mediation"), AvailabilityStatus.BUSY,
                14, "Mumbai", today.minusYears(5));
        Lawyer vikramCounsel = lawyer(vikramUser, "KA/0987/2009", 15, "7500.00",
                "Tax controversy, patent prosecution and regulatory advisory lead.",
                Set.of("Taxation", "Intellectual Property", "Regulatory"), AvailabilityStatus.AVAILABLE,
                20, "Bengaluru", today.minusYears(12));
        Lawyer nehaCounsel = lawyer(nehaUser, "MH/3421/2018", 8, "4200.00",
                "Employment law, workplace investigations and labour compliance advisor.",
                Set.of("Labour Law", "Employment", "Intellectual Property"), AvailabilityStatus.ON_LEAVE,
                12, "Mumbai", today.minusYears(4));

        Court delhiDistrict = court("CRT-DL-DIST", "Delhi District Court", "District Court",
                "Delhi", "Sher Shah Road, New Delhi", "Delhi", "Delhi", "011-23380000",
                "Hon'ble Justice R. K. Bansal");
        Court delhiHigh = court("CRT-DL-HC", "Delhi High Court", "High Court",
                "Delhi", "Sher Shah Road, New Delhi", "Delhi", "Delhi", "011-23380001",
                "Hon'ble Justice Meenakshi Arora");
        Court bombayHigh = court("CRT-MH-HC", "Bombay High Court", "High Court",
                "Maharashtra", "Fort, Mumbai", "Mumbai", "Maharashtra", "022-22660000",
                "Hon'ble Justice S. P. Deshmukh");
        Court nclt = court("CRT-NCLT-MUM", "National Company Law Tribunal", "Tribunal",
                "Mumbai Bench", "Bandra Kurla Complex, Mumbai", "Mumbai", "Maharashtra", "022-26590000",
                "Hon'ble Member N. Krishnan");
        Court familyCourt = court("CRT-MH-FAM", "Family Court Mumbai", "Family Court",
                "Mumbai", "Dadar, Mumbai", "Mumbai", "Maharashtra", "022-24300000",
                "Hon'ble Principal Judge A. Fernandes");
        Court itat = court("CRT-ITAT-BLR", "Income Tax Appellate Tribunal", "Tribunal",
                "Bengaluru Bench", "Queen's Road, Bengaluru", "Bengaluru", "Karnataka", "080-22280000",
                "Hon'ble Accountant Member P. Raghavan");
        Court supreme = court("CRT-SC-IN", "Supreme Court of India", "Apex Court",
                "India", "Tilak Marg, New Delhi", "New Delhi", "Delhi", "011-23380002",
                "Hon'ble Chief Justice V. Ramaswamy");

        Client rajesh = client("CLX-0001", ClientType.INDIVIDUAL, "Rajesh Sharma", null,
                "rajesh.sharma@example.com", "+91 98200 20001", "12 Ashoka Enclave, Sector 34",
                "Gurugram", "Haryana", "122001", null, clientRajesh, priyaCounsel, firmAdmin,
                today.minusMonths(10));
        Client nexus = client("CLX-0002", ClientType.CORPORATE, "Nexus Technologies Pvt Ltd", "Ananya Iyer",
                "legal@nexustech.example", "+91 98200 20002", "Plot 45, Cyber City, Phase 2",
                "Gurugram", "Haryana", "122002", "AAACN1234F", clientNexus, aishaCounsel, firmAdmin,
                today.minusYears(3));
        Client meera = client("CLX-0003", ClientType.INDIVIDUAL, "Meera Kapoor", null,
                "meera.kapoor@example.com", "+91 98200 20003", "Flat 8B, Sea Breeze, Worli",
                "Mumbai", "Maharashtra", "400018", null, null, priyaCounsel, firmAdmin,
                today.minusMonths(8));
        Client greenleafClient = client("CLX-0004", ClientType.CORPORATE, "GreenLeaf Foods Pvt Ltd", "Sanjay Kulkarni",
                "legal@greenleaf.example", "+91 98200 20004", "22 Industrial Estate, Andheri East",
                "Mumbai", "Maharashtra", "400069", "AAACG4567L", null, aishaCounsel, firmAdmin,
                today.minusYears(2));
        Client auroraClient = client("CLX-0005", ClientType.CORPORATE, "Aurora Bank Ltd", "Farah Khan",
                "legal@aurorabank.example", "+91 98200 20005", "Aurora Tower, BKC",
                "Mumbai", "Maharashtra", "400051", "AAACA7890B", null, nehaCounsel, firmAdmin,
                today.minusYears(5));
        Client saanviClient = client("CLX-0006", ClientType.CORPORATE, "Saanvi Retail LLP", "Deepak Jain",
                "legal@saanviretail.example", "+91 98200 20006", "Unit 14, Lajpat Nagar II",
                "New Delhi", "Delhi", "110024", "AABFS1122K", null, priyaCounsel, firmAdmin,
                today.minusMonths(14));
        Client deccanClient = client("CLX-0007", ClientType.CORPORATE, "Deccan Textiles Ltd", "Ramesh Rao",
                "legal@deccantextiles.example", "+91 98200 20007", "18 Mill Road, Peenya",
                "Bengaluru", "Karnataka", "560058", "AAACD3344M", null, vikramCounsel, firmAdmin,
                today.minusYears(6));
        Client orionClient = client("CLX-0008", ClientType.CORPORATE, "Orion Pharma Ltd", "Dr. Kavita Menon",
                "legal@orionpharma.example", "+91 98200 20008", "Orion Research Park, Whitefield",
                "Bengaluru", "Karnataka", "560066", "AAACO5566P", null, vikramCounsel, firmAdmin,
                today.minusYears(4));
        Client vikramSethi = client("CLX-0009", ClientType.INDIVIDUAL, "Vikram Sethi", null,
                "vikram.sethi@example.com", "+91 98200 20009", "C-17, Greater Kailash I",
                "New Delhi", "Delhi", "110048", null, null, rohanCounsel, firmAdmin,
                today.minusMonths(11));
        Client arjunClient = client("CLX-0010", ClientType.INDIVIDUAL, "Arjun Rao", null,
                "arjun.rao@example.com", "+91 98200 20010", "44 Jayanagar 4th Block",
                "Bengaluru", "Karnataka", "560011", null, null, rohanCounsel, firmAdmin,
                today.minusYears(2));
        Client bluewaveClient = client("CLX-0011", ClientType.CORPORATE, "Bluewave Logistics Ltd", "Nikhil Verma",
                "legal@bluewave.example", "+91 98200 20011", "Bluewave House, Sector 18",
                "Noida", "Uttar Pradesh", "201301", "AAACB7788Q", null, aishaCounsel, firmAdmin,
                today.minusYears(3));
        Client karanClient = client("CLX-0012", ClientType.INDIVIDUAL, "Karan Malhotra", null,
                "karan.malhotra@example.com", "+91 98200 20012", "7 Palm Grove, Bandra West",
                "Mumbai", "Maharashtra", "400050", null, null, priyaCounsel, firmAdmin,
                today.minusMonths(6));
        Client sunriseClient = client("CLX-0013", ClientType.CORPORATE, "Sunrise Hospitality Ltd", "Maya Pillai",
                "legal@sunrisehospitality.example", "+91 98200 20013", "Sunrise Plaza, MG Road",
                "Bengaluru", "Karnataka", "560001", "AAACS9900R", null, aishaCounsel, firmAdmin,
                today.minusYears(1));
        Client vermaClient = client("CLX-0014", ClientType.INDIVIDUAL, "Verma Family Office", "Sudhir Verma",
                "office@vermafamily.example", "+91 98200 20014", "9 Civil Lines",
                "Lucknow", "Uttar Pradesh", "226001", null, null, rohanCounsel, firmAdmin,
                today.minusYears(3));
        Client sharmaRetail = client("CLX-0015", ClientType.CORPORATE, "Sharma Retail Ventures", "Neelam Sharma",
                "legal@sharmaretail.example", "+91 98200 20015", "31 Ring Road, Lajpat Nagar",
                "New Delhi", "Delhi", "110024", "AAACS2233T", null, aishaCounsel, firmAdmin,
                today.minusMonths(4));
        sharmaRetail.setStatus(ClientStatus.INACTIVE);

        LegalCase sharma = legalCase("Property dispute over Sector 34 commercial plot", CaseCategory.PROPERTY,
                CaseType.LITIGATION, CaseStatus.OPEN, CasePriority.HIGH, rajesh, priyaCounsel, delhiDistrict,
                "Meridian Infrastructure Pvt Ltd", "Meridian Infrastructure Pvt Ltd",
                "Adv. S. Chatterjee", today.minusMonths(10), null,
                "Client alleges encroachment and defective title transfer of a commercial plot in Gurugram.",
                firmAdmin);
        LegalCase stateSethi = legalCase("State v. Vikram Sethi - criminal appeal", CaseCategory.CRIMINAL,
                CaseType.LITIGATION, CaseStatus.IN_PROGRESS, CasePriority.CRITICAL, vikramSethi, rohanCounsel,
                delhiDistrict, "State (NCT of Delhi)", "State (NCT of Delhi)",
                "Public Prosecutor", today.minusMonths(13), null,
                "Appeal against conviction in a financial fraud matter; bail and evidence review underway.",
                firmAdmin);
        LegalCase nexusArb = legalCase("Nexus Technologies v. CloudSphere Solutions", CaseCategory.CORPORATE,
                CaseType.ARBITRATION, CaseStatus.IN_PROGRESS, CasePriority.HIGH, nexus, aishaCounsel, nclt,
                "CloudSphere Solutions Inc.", "CloudSphere Solutions Inc.",
                "Adv. R. Iyer", today.minusMonths(15), null,
                "Breach of master services agreement and delay in milestone delivery; SIAC-seated arbitration.",
                firmAdmin);
        LegalCase kapoor = legalCase("Meera Kapoor v. Anil Kapoor - matrimonial petition", CaseCategory.FAMILY,
                CaseType.LITIGATION, CaseStatus.HEARING, CasePriority.MEDIUM, meera, priyaCounsel, familyCourt,
                "Anil Kapoor", "Anil Kapoor", "Adv. T. Deshpande", today.minusMonths(9), null,
                "Petition for divorce and ancillary relief; interim maintenance and custody are contested.",
                firmAdmin);
        LegalCase greenleafCase = legalCase("GreenLeaf trademark opposition - NUTRILEAF mark", CaseCategory.INTELLECTUAL_PROPERTY,
                CaseType.ADVISORY, CaseStatus.OPEN, CasePriority.HIGH, greenleafClient, vikramCounsel, delhiHigh,
                "NutriHarvest Foods Ltd", "NutriHarvest Foods Ltd", "Adv. P. Sengupta",
                today.minusMonths(4), null,
                "Opposition to a deceptively similar mark; evidence of prior use and market surveys compiled.",
                firmAdmin);
        LegalCase auroraCase = legalCase("Aurora Bank - senior executive termination challenge", CaseCategory.LABOR,
                CaseType.LITIGATION, CaseStatus.IN_PROGRESS, CasePriority.HIGH, auroraClient, nehaCounsel, bombayHigh,
                "Rakesh Malhotra", "Rakesh Malhotra", "Adv. M. Kulkarni",
                today.minusMonths(7), null,
                "Challenge to termination of a senior executive; policy interpretation and due process review.",
                firmAdmin);
        LegalCase saanviCase = legalCase("Saanvi Retail lease renewal dispute", CaseCategory.PROPERTY,
                CaseType.LITIGATION, CaseStatus.INTAKE, CasePriority.LOW, saanviClient, priyaCounsel, delhiDistrict,
                "Lajpat Properties LLP", "Lajpat Properties LLP", "Adv. N. Bansal",
                today.minusMonths(1), null,
                "Landlord disputes renewal terms and claims arrears; documents are being collected.",
                firmAdmin);
        LegalCase deccanCase = legalCase("Deccan Textiles - income tax assessment appeal", CaseCategory.TAX,
                CaseType.LITIGATION, CaseStatus.ON_HOLD, CasePriority.MEDIUM, deccanClient, vikramCounsel, itat,
                "Assistant Commissioner of Income Tax", "Income Tax Department", "Senior Standing Counsel",
                today.minusMonths(16), null,
                "Appeal against transfer pricing adjustment; awaits expert valuation report.",
                firmAdmin);
        LegalCase orionCase = legalCase("Orion Pharma patent infringement - ONX-441", CaseCategory.INTELLECTUAL_PROPERTY,
                CaseType.LITIGATION, CaseStatus.HEARING, CasePriority.CRITICAL, orionClient, vikramCounsel, delhiHigh,
                "Cipla Generics Ltd", "Cipla Generics Ltd", "Adv. D. Khanna",
                today.minusMonths(18), null,
                "Interim injunction sought against generic launch; technical expert evidence is central.",
                firmAdmin);
        LegalCase arjunCase = legalCase("Arjun Rao v. Vue Electronics - consumer complaint", CaseCategory.CIVIL,
                CaseType.LITIGATION, CaseStatus.CLOSED, CasePriority.LOW, arjunClient, rohanCounsel, delhiDistrict,
                "Vue Electronics Pvt Ltd", "Vue Electronics Pvt Ltd", "Adv. H. Sood",
                today.minusYears(2), today.minusMonths(3),
                "Defective appliance claim; settled with refund and compensation.",
                firmAdmin);
        LegalCase bluewaveCase = legalCase("Bluewave Logistics - freight arbitration", CaseCategory.CORPORATE,
                CaseType.ARBITRATION, CaseStatus.JUDGMENT, CasePriority.HIGH, bluewaveClient, aishaCounsel, nclt,
                "Coastal Freight Alliance", "Coastal Freight Alliance", "Adv. V. Shetty",
                today.minusYears(2), today.minusMonths(7),
                "Arbitral award obtained on demurrage and detention charges; enforcement in progress.",
                firmAdmin);
        LegalCase karanCase = legalCase("Karan Malhotra - child custody petition", CaseCategory.FAMILY,
                CaseType.LITIGATION, CaseStatus.HEARING, CasePriority.HIGH, karanClient, priyaCounsel, familyCourt,
                "Sneha Malhotra", "Sneha Malhotra", "Adv. A. Lobo",
                today.minusMonths(8), null,
                "Contested custody and visitation schedule; guardian ad litem report awaited.",
                firmAdmin);
        LegalCase sunriseCase = legalCase("Sunrise Hospitality acquisition of Raintree Resorts", CaseCategory.CORPORATE,
                CaseType.TRANSACTIONAL, CaseStatus.IN_PROGRESS, CasePriority.MEDIUM, sunriseClient, aishaCounsel, null,
                "Raintree Resorts Pvt Ltd", "Raintree Resorts Pvt Ltd", "Adv. K. Raman",
                today.minusMonths(6), null,
                "Share acquisition and hotel management transition; due diligence and SPA negotiation ongoing.",
                firmAdmin);
        LegalCase vermaCase = legalCase("Verma family succession and probate dispute", CaseCategory.CIVIL,
                CaseType.LITIGATION, CaseStatus.APPEALED, CasePriority.MEDIUM, vermaClient, rohanCounsel, delhiHigh,
                "Anil Verma", "Anil Verma", "Adv. G. Mathur",
                today.minusYears(3), null,
                "Challenge to probate of a family will; appeal pending before the Delhi High Court.",
                firmAdmin);

        hearing(sharma, delhiDistrict, dateTime(today.minusMonths(8), 11, 0), "Framing of issues",
                HearingStatus.COMPLETED, "Issues framed. Defendant directed to file written statement.",
                dateTime(today.minusMonths(6), 11, 0), true, rohanUser, today.minusMonths(8));
        hearing(sharma, delhiDistrict, dateTime(today.minusMonths(6), 11, 0), "Evidence - plaintiff",
                HearingStatus.COMPLETED, "Affidavit of evidence tendered and marked Exhibit P-1.",
                dateTime(today.plusDays(16), 10, 30), true, rohanUser, today.minusMonths(6));
        hearing(sharma, delhiDistrict, dateTime(today.plusDays(16), 10, 30), "Cross examination",
                HearingStatus.SCHEDULED, null, null, false, priyaUser, today.minusMonths(1));
        hearing(sharma, delhiDistrict, dateTime(today.plusDays(51), 10, 30), "Final arguments",
                HearingStatus.SCHEDULED, null, null, false, priyaUser, today.minusMonths(1));

        hearing(stateSethi, delhiDistrict, dateTime(today.minusMonths(7), 10, 0), "Bail hearing",
                HearingStatus.COMPLETED, "Bail granted on conditions; passport deposited.",
                dateTime(today.plusDays(8), 10, 0), true, rohanUser, today.minusMonths(7));
        hearing(stateSethi, delhiDistrict, dateTime(today.minusMonths(3), 10, 0), "Appeal admission",
                HearingStatus.ADJOURNED, "Adjourned at the request of the prosecution.",
                dateTime(today.plusDays(8), 10, 0), false, rohanUser, today.minusMonths(3));
        hearing(stateSethi, delhiDistrict, dateTime(today.plusDays(8), 10, 0), "Arguments on charge",
                HearingStatus.SCHEDULED, null, null, false, rohanUser, today.minusMonths(1));

        hearing(nexusArb, nclt, dateTime(today.minusMonths(5), 14, 0), "First procedural hearing",
                HearingStatus.COMPLETED, "Tribunal constituted. Procedural timetable issued.",
                dateTime(today.plusDays(6), 14, 0), true, aishaUser, today.minusMonths(5));
        hearing(nexusArb, nclt, dateTime(today.plusDays(6), 14, 0), "Document production",
                HearingStatus.SCHEDULED, null, null, false, aishaUser, today.minusMonths(1));
        hearing(nexusArb, nclt, dateTime(today.plusDays(65), 14, 0), "Evidentiary hearing",
                HearingStatus.SCHEDULED, null, null, false, aishaUser, today.minusMonths(1));

        hearing(kapoor, familyCourt, dateTime(today.minusMonths(2), 11, 30), "Interim maintenance",
                HearingStatus.COMPLETED, "Interim maintenance fixed at INR 45,000 per month.",
                dateTime(today.plusDays(2), 11, 30), true, priyaUser, today.minusMonths(2));
        hearing(kapoor, familyCourt, dateTime(today.plusDays(2), 11, 30), "Counselling report",
                HearingStatus.SCHEDULED, null, null, false, priyaUser, today.minusMonths(1));

        hearing(auroraCase, bombayHigh, dateTime(today.minusMonths(4), 15, 0), "Notice of motion",
                HearingStatus.COMPLETED, "Notice issued; affidavit in reply directed.",
                dateTime(today.plusDays(13), 15, 0), false, nehaUser, today.minusMonths(4));
        hearing(auroraCase, bombayHigh, dateTime(today.plusDays(13), 15, 0), "Interim relief",
                HearingStatus.SCHEDULED, null, null, false, nehaUser, today.minusMonths(1));

        hearing(deccanCase, itat, dateTime(today.plusDays(49), 10, 30), "Stay application",
                HearingStatus.SCHEDULED, null, null, false, vikramUser, today.minusMonths(1));

        hearing(orionCase, delhiHigh, dateTime(today.minusMonths(3), 10, 30), "Interim injunction",
                HearingStatus.COMPLETED, "Injunction extended; expert affidavit to be filed.",
                dateTime(today.plusDays(7), 10, 30), true, vikramUser, today.minusMonths(3));
        hearing(orionCase, delhiHigh, dateTime(today.plusDays(7), 10, 30), "Expert evidence",
                HearingStatus.SCHEDULED, null, null, false, vikramUser, today.minusMonths(1));
        hearing(orionCase, delhiHigh, dateTime(today.plusDays(57), 10, 30), "Final hearing",
                HearingStatus.SCHEDULED, null, null, false, vikramUser, today.minusMonths(1));

        hearing(arjunCase, delhiDistrict, dateTime(today.minusYears(1), 11, 0), "Final disposal",
                HearingStatus.COMPLETED, "Complaint allowed; refund and compensation awarded.",
                null, true, rohanUser, today.minusYears(1));

        hearing(bluewaveCase, nclt, dateTime(today.minusMonths(9), 14, 30), "Award pronouncement",
                HearingStatus.COMPLETED, "Award passed in favour of Bluewave Logistics Ltd.",
                null, true, aishaUser, today.minusMonths(9));

        hearing(karanCase, familyCourt, dateTime(today.minusMonths(2), 12, 0), "Interim visitation",
                HearingStatus.COMPLETED, "Interim visitation schedule agreed by parties.",
                dateTime(today.plusDays(9), 12, 0), false, priyaUser, today.minusMonths(2));
        hearing(karanCase, familyCourt, dateTime(today.plusDays(9), 12, 0), "Guardian report",
                HearingStatus.SCHEDULED, null, null, false, priyaUser, today.minusMonths(1));
        hearing(karanCase, familyCourt, dateTime(today.plusDays(72), 12, 0), "Custody arguments",
                HearingStatus.SCHEDULED, null, null, false, priyaUser, today.minusMonths(1));

        hearing(vermaCase, delhiHigh, dateTime(today.plusDays(19), 10, 0), "Appeal hearing",
                HearingStatus.SCHEDULED, null, null, false, rohanUser, today.minusMonths(1));

        scheduleNextHearing(sharma);
        scheduleNextHearing(stateSethi);
        scheduleNextHearing(nexusArb);
        scheduleNextHearing(kapoor);
        scheduleNextHearing(auroraCase);
        scheduleNextHearing(deccanCase);
        scheduleNextHearing(orionCase);
        scheduleNextHearing(karanCase);
        scheduleNextHearing(vermaCase);

        createTimeline(sharma, "CASE_REGISTERED", "Case registered and engagement letter executed.",
                firmAdmin, today.minusMonths(10).atTime(9, 30));
        createTimeline(sharma, "LAWYER_ASSIGNED", "Matter assigned to Adv. Priya Nair.",
                firmAdmin, today.minusMonths(10).atTime(10, 0));
        createTimeline(sharma, "HEARING_SCHEDULED", "First hearing scheduled before Delhi District Court.",
                priyaUser, today.minusMonths(9).atTime(12, 0));
        createTimeline(sharma, "DOCUMENT_UPLOADED", "Title deed extract uploaded to the document vault.",
                priyaUser, today.minusMonths(8).atTime(15, 10));
        createTimeline(stateSethi, "CASE_REGISTERED", "Criminal appeal file opened after client conference.",
                firmAdmin, today.minusMonths(13).atTime(11, 0));
        createTimeline(stateSethi, "LAWYER_ASSIGNED", "Matter assigned to Adv. Rohan Mehta.",
                firmAdmin, today.minusMonths(13).atTime(11, 15));
        createTimeline(stateSethi, "STATUS_UPDATED", "Status changed to IN_PROGRESS after bail order.",
                rohanUser, today.minusMonths(7).atTime(16, 30));
        createTimeline(nexusArb, "CASE_REGISTERED", "Arbitration file opened and tribunal notified.",
                firmAdmin, today.minusMonths(15).atTime(10, 0));
        createTimeline(nexusArb, "LAWYER_ASSIGNED", "Matter assigned to Adv. Aisha Rahman.",
                firmAdmin, today.minusMonths(15).atTime(10, 30));
        createTimeline(nexusArb, "DOCUMENT_UPLOADED", "Master services agreement uploaded.",
                aishaUser, today.minusMonths(14).atTime(14, 0));
        createTimeline(nexusArb, "INVOICE_ISSUED", "Invoice INV-2026-0001 issued for arbitration work.",
                finance, today.minusMonths(1).atTime(17, 0));
        createTimeline(kapoor, "CASE_REGISTERED", "Matrimonial petition filed and client briefed.",
                firmAdmin, today.minusMonths(9).atTime(9, 45));
        createTimeline(kapoor, "LAWYER_ASSIGNED", "Matter assigned to Adv. Priya Nair.",
                firmAdmin, today.minusMonths(9).atTime(10, 0));
        createTimeline(kapoor, "HEARING_SCHEDULED", "Interim maintenance hearing scheduled.",
                priyaUser, today.minusMonths(3).atTime(11, 0));
        createTimeline(greenleafCase, "CASE_REGISTERED", "Trademark opposition engagement opened.",
                firmAdmin, today.minusMonths(4).atTime(10, 15));
        createTimeline(greenleafCase, "DOCUMENT_UPLOADED", "Opposition notice and market survey uploaded.",
                vikramUser, today.minusMonths(3).atTime(15, 30));
        createTimeline(auroraCase, "CASE_REGISTERED", "Employment dispute file opened.",
                firmAdmin, today.minusMonths(7).atTime(9, 0));
        createTimeline(auroraCase, "LAWYER_ASSIGNED", "Matter assigned to Adv. Neha Gupta.",
                firmAdmin, today.minusMonths(7).atTime(9, 20));
        createTimeline(deccanCase, "CASE_REGISTERED", "Tax appeal registered before ITAT Bengaluru.",
                firmAdmin, today.minusMonths(16).atTime(12, 0));
        createTimeline(deccanCase, "STATUS_UPDATED", "Status changed to ON_HOLD pending valuation report.",
                vikramUser, today.minusMonths(5).atTime(16, 0));
        createTimeline(orionCase, "CASE_REGISTERED", "Patent infringement suit filed.",
                firmAdmin, today.minusMonths(18).atTime(10, 0));
        createTimeline(orionCase, "LAWYER_ASSIGNED", "Matter assigned to Adv. Vikram Desai.",
                firmAdmin, today.minusMonths(18).atTime(10, 30));
        createTimeline(orionCase, "DOCUMENT_UPLOADED", "Patent specification and claim chart uploaded.",
                vikramUser, today.minusMonths(17).atTime(14, 30));
        createTimeline(karanCase, "CASE_REGISTERED", "Custody petition filed.",
                firmAdmin, today.minusMonths(8).atTime(10, 0));
        createTimeline(karanCase, "LAWYER_ASSIGNED", "Matter assigned to Adv. Priya Nair.",
                firmAdmin, today.minusMonths(8).atTime(10, 20));
        createTimeline(sunriseCase, "CASE_REGISTERED", "Acquisition due diligence commenced.",
                firmAdmin, today.minusMonths(6).atTime(9, 30));
        createTimeline(vermaCase, "CASE_REGISTERED", "Probate dispute file opened.",
                firmAdmin, today.minusYears(3).atTime(10, 0));
        createTimeline(vermaCase, "STATUS_UPDATED", "Status changed to APPEALED.",
                rohanUser, today.minusMonths(5).atTime(15, 0));
        createTimeline(arjunCase, "CASE_REGISTERED", "Consumer complaint filed.",
                firmAdmin, today.minusYears(2).atTime(10, 0));
        createTimeline(arjunCase, "STATUS_UPDATED", "Status changed to CLOSED after settlement.",
                rohanUser, today.minusMonths(3).atTime(12, 0));
        createTimeline(bluewaveCase, "CASE_REGISTERED", "Arbitration reference filed.",
                firmAdmin, today.minusYears(2).atTime(10, 0));
        createTimeline(bluewaveCase, "STATUS_UPDATED", "Award pronounced; status moved to JUDGMENT.",
                aishaUser, today.minusMonths(9).atTime(14, 45));

        LegalDocument docSharmaSummary = document(sharma, DocumentCategory.PLEADING, DocumentAccessLevel.CASE_TEAM,
                "case-summary.txt", "Synthetic case summary and relief matrix", aishaUser,
                "Synthetic case summary for the Sharma property dispute. No legal authenticity is claimed.\n");
        document(sharma, DocumentCategory.CORRESPONDENCE, DocumentAccessLevel.FIRM,
                "title-deed-extract.txt", "Indexed extract of the registered title deed", priyaUser,
                "Synthetic title deed extract used for demonstration purposes only.\n");
        LegalDocument docSharmaStrategy = document(sharma, DocumentCategory.OTHER, DocumentAccessLevel.PRIVATE,
                "litigation-strategy.txt", "Internal litigation strategy note", priyaUser,
                "Synthetic internal strategy note. Restricted to lead counsel and administrators.\n");
        LegalDocument docArbContract = document(nexusArb, DocumentCategory.CONTRACT, DocumentAccessLevel.CASE_TEAM,
                "master-services-agreement.txt", "Executed master services agreement", aishaUser,
                "Synthetic master services agreement with milestone and termination clauses.\n");
        LegalDocument docArbNotice = document(nexusArb, DocumentCategory.CORRESPONDENCE, DocumentAccessLevel.FIRM,
                "arbitration-notice.txt", "Notice invoking arbitration", aishaUser,
                "Synthetic arbitration notice invoking the dispute resolution clause.\n");
        document(nexusArb, DocumentCategory.EVIDENCE, DocumentAccessLevel.CASE_TEAM,
                "evidence-bundle-index.txt", "Index of documents produced in arbitration", assistant,
                "Synthetic evidence bundle index with exhibit numbering.\n");
        document(stateSethi, DocumentCategory.COURT_ORDER, DocumentAccessLevel.CASE_TEAM,
                "bail-order.txt", "Certified copy of bail order", rohanUser,
                "Synthetic bail order summary with conditions recorded.\n");
        LegalDocument docWitness = document(stateSethi, DocumentCategory.EVIDENCE, DocumentAccessLevel.PRIVATE,
                "witness-statement.txt", "Witness statement for internal review", rohanUser,
                "Synthetic witness statement prepared for internal review only.\n");
        document(kapoor, DocumentCategory.PLEADING, DocumentAccessLevel.CASE_TEAM,
                "petition-draft.txt", "Draft matrimonial petition", priyaUser,
                "Synthetic matrimonial petition draft for demonstration purposes.\n");
        document(kapoor, DocumentCategory.OTHER, DocumentAccessLevel.FIRM,
                "mediation-notes.txt", "Mediation session notes", priyaUser,
                "Synthetic mediation notes summarising settlement discussions.\n");
        document(greenleafCase, DocumentCategory.PLEADING, DocumentAccessLevel.CASE_TEAM,
                "trademark-opposition.txt", "Trademark opposition and supporting grounds", vikramUser,
                "Synthetic trademark opposition with prior-use evidence references.\n");
        document(greenleafCase, DocumentCategory.CORRESPONDENCE, DocumentAccessLevel.FIRM,
                "market-survey-summary.txt", "Consumer perception survey summary", assistant,
                "Synthetic market survey summary for the NUTRILEAF opposition.\n");
        document(auroraCase, DocumentCategory.CORRESPONDENCE, DocumentAccessLevel.CASE_TEAM,
                "termination-letter.txt", "Termination letter issued to the executive", nehaUser,
                "Synthetic termination letter with clause references.\n");
        LegalDocument docTaxOrder = document(deccanCase, DocumentCategory.COURT_ORDER, DocumentAccessLevel.CASE_TEAM,
                "tax-assessment-order.txt", "Assessment order under appeal", vikramUser,
                "Synthetic transfer pricing assessment order summary.\n");
        document(deccanCase, DocumentCategory.OTHER, DocumentAccessLevel.PRIVATE,
                "valuation-note.txt", "Internal valuation note", vikramUser,
                "Synthetic valuation note restricted to the tax team.\n");
        LegalDocument docPatent = document(orionCase, DocumentCategory.PLEADING, DocumentAccessLevel.CASE_TEAM,
                "patent-specification.txt", "Patent specification extract for ONX-441", vikramUser,
                "Synthetic patent specification extract with claims and prosecution history.\n");
        document(orionCase, DocumentCategory.EVIDENCE, DocumentAccessLevel.PRIVATE,
                "infringement-analysis.txt", "Technical infringement analysis", vikramUser,
                "Synthetic technical infringement analysis restricted to counsel.\n");
        document(sunriseCase, DocumentCategory.CONTRACT, DocumentAccessLevel.CASE_TEAM,
                "term-sheet.txt", "Non-binding term sheet for the acquisition", aishaUser,
                "Synthetic non-binding term sheet with indicative valuation.\n");
        document(sunriseCase, DocumentCategory.OTHER, DocumentAccessLevel.FIRM,
                "due-diligence-checklist.txt", "Acquisition due diligence checklist", assistant,
                "Synthetic due diligence checklist covering corporate, tax and employment workstreams.\n");
        document(vermaCase, DocumentCategory.COURT_ORDER, DocumentAccessLevel.CASE_TEAM,
                "probate-petition.txt", "Probate petition and annexures", rohanUser,
                "Synthetic probate petition summary for the Verma family matter.\n");

        versionTwo(docSharmaSummary, "Updated case summary with revised relief matrix", priyaUser,
                "Synthetic revised case summary version two.\n");
        versionTwo(docArbContract, "Executed version with amended indemnity clause", aishaUser,
                "Synthetic amended master services agreement version two.\n");
        versionTwo(docTaxOrder, "Annotated assessment order with appeal grounds", vikramUser,
                "Synthetic annotated assessment order version two.\n");
        versionTwo(docPatent, "Revised claim chart for interim injunction", vikramUser,
                "Synthetic revised patent claim chart version two.\n");

        accessLog(docSharmaSummary, priyaUser, "UPLOAD", today.minusMonths(8).atTime(15, 10));
        accessLog(docSharmaSummary, aishaUser, "PREVIEW", today.minusMonths(7).atTime(11, 5));
        accessLog(docSharmaSummary, firmAdmin, "DOWNLOAD", today.minusMonths(2).atTime(16, 20));
        accessLog(docSharmaStrategy, priyaUser, "UPLOAD", today.minusMonths(7).atTime(9, 40));
        accessLog(docSharmaStrategy, admin, "PREVIEW", today.minusMonths(6).atTime(12, 15));
        accessLog(docArbContract, aishaUser, "UPLOAD", today.minusMonths(14).atTime(14, 0));
        accessLog(docArbContract, finance, "DOWNLOAD", today.minusMonths(1).atTime(10, 30));
        accessLog(docArbNotice, aishaUser, "UPLOAD", today.minusMonths(13).atTime(11, 20));
        accessLog(docWitness, rohanUser, "UPLOAD", today.minusMonths(5).atTime(18, 0));
        accessLog(docTaxOrder, vikramUser, "UPLOAD", today.minusMonths(12).atTime(13, 45));
        accessLog(docTaxOrder, assistant, "PREVIEW", today.minusMonths(11).atTime(10, 10));
        accessLog(docPatent, vikramUser, "UPLOAD", today.minusMonths(17).atTime(14, 30));
        accessLog(docPatent, aishaUser, "PREVIEW", today.minusMonths(4).atTime(9, 50));

        Evidence evSharma = evidence(sharma, EvidenceCategory.DIGITAL, EvidenceStatus.ADMITTED,
                "Geo-tagged photographs of the disputed plot", "Photographs captured during site inspection.",
                today.minusMonths(7), today.minusMonths(6), "Sector 34, Gurugram", rohanUser, rohanUser,
                "documents/evidence-photos.txt",
                "Synthetic evidence file describing eight geo-tagged site photographs.\n");
        Evidence evSethi = evidence(stateSethi, EvidenceCategory.DIGITAL, EvidenceStatus.SUBMITTED,
                "CCTV footage extract from office lobby", "Certified extract supplied by the building manager.",
                today.minusMonths(5), today.minusMonths(4), "Greater Kailash I, New Delhi", rohanUser, rohanUser,
                "documents/cctv-extract.txt",
                "Synthetic evidence file describing CCTV footage metadata and hash values.\n");
        Evidence evKapoor = evidence(kapoor, EvidenceCategory.DOCUMENTARY, EvidenceStatus.COLLECTED,
                "Marriage certificate and joint account statements", "Originals verified by counsel.",
                today.minusMonths(8), null, "Mumbai", priyaUser, null, null, null);
        Evidence evOrion = evidence(orionCase, EvidenceCategory.EXPERT, EvidenceStatus.ADMITTED,
                "Independent laboratory report on ONX-441", "Report prepared by an independent pharma lab.",
                today.minusMonths(10), today.minusMonths(9), "Bengaluru", vikramUser, vikramUser,
                "documents/expert-lab-report.txt",
                "Synthetic expert laboratory report summary comparing the disputed formulations.\n");
        Evidence evAurora = evidence(auroraCase, EvidenceCategory.DOCUMENTARY, EvidenceStatus.SUBMITTED,
                "Termination email chain and HR notes", "Email chain produced by the client HR team.",
                today.minusMonths(6), today.minusMonths(5), "Mumbai", nehaUser, nehaUser,
                "documents/termination-email-chain.txt",
                "Synthetic termination email chain with HR review notes.\n");
        Evidence evVerma = evidence(vermaCase, EvidenceCategory.PHYSICAL, EvidenceStatus.COLLECTED,
                "Original will dated 14 March 2019", "Original document held in the firm safe custody.",
                today.minusYears(2), null, "Firm safe custody, New Delhi", rohanUser, null, null, null);

        custody(evSharma, "REGISTERED", "Evidence registered in the matter file.", rohanUser, today.minusMonths(7));
        custody(evSharma, "FILE_ATTACHED", "Photographs ingested into the digital vault.", rohanUser, today.minusMonths(7));
        custody(evSharma, "SUBMITTED", "Evidence submitted before the Delhi District Court.", rohanUser, today.minusMonths(6));
        custody(evSethi, "REGISTERED", "CCTV extract received from the building manager.", rohanUser, today.minusMonths(5));
        custody(evSethi, "SUBMITTED", "Extract submitted with the appeal papers.", rohanUser, today.minusMonths(4));
        custody(evKapoor, "REGISTERED", "Originals verified and logged.", priyaUser, today.minusMonths(8));
        custody(evOrion, "REGISTERED", "Expert report received in sealed cover.", vikramUser, today.minusMonths(10));
        custody(evOrion, "SUBMITTED", "Report tendered before the Delhi High Court.", vikramUser, today.minusMonths(9));
        custody(evAurora, "REGISTERED", "Email chain preserved with hash values.", nehaUser, today.minusMonths(6));
        custody(evAurora, "SUBMITTED", "Email chain filed with the statement of claim.", nehaUser, today.minusMonths(5));
        custody(evVerma, "REGISTERED", "Original will deposited in safe custody.", rohanUser, today.minusYears(2));
        custody(evVerma, "ACCESSED", "Original inspected in the presence of the client.", rohanUser, today.minusMonths(9));

        task(sharma, "Draft replication to written statement", "Respond to the defendant's written statement.",
                priyaCounsel, firmAdmin, today.minusDays(2), TaskStatus.IN_PROGRESS, TaskPriority.HIGH, null);
        task(sharma, "Collect property tax receipts", "Obtain receipts from the municipal authority.",
                priyaCounsel, firmAdmin, today.plusDays(4), TaskStatus.TODO, TaskPriority.MEDIUM, null);
        task(sharma, "File court fees for exhibit marking", "Complete court fee formalities.",
                rohanCounsel, firmAdmin, today.minusDays(6), TaskStatus.TODO, TaskPriority.URGENT, null);
        task(stateSethi, "Prepare defence witness list", "Finalise witnesses and synopsis of testimony.",
                rohanCounsel, firmAdmin, today.plusDays(3), TaskStatus.IN_PROGRESS, TaskPriority.URGENT, null);
        task(stateSethi, "Review supplementary charge sheet", "Identify contradictions for cross examination.",
                rohanCounsel, firmAdmin, today.plusDays(1), TaskStatus.TODO, TaskPriority.HIGH, null);
        task(stateSethi, "Client conference on plea strategy", "Conduct conference at the Delhi office.",
                rohanCounsel, firmAdmin, today.minusDays(10), TaskStatus.DONE, TaskPriority.MEDIUM,
                today.minusDays(9).atTime(17, 0));
        task(nexusArb, "Compile arbitration evidence bundle", "Coordinate exhibit numbering with the assistant.",
                aishaCounsel, firmAdmin, today.plusDays(5), TaskStatus.IN_PROGRESS, TaskPriority.HIGH, null);
        task(nexusArb, "Legal research on limitation defence", "Prepare research note for the tribunal.",
                aishaCounsel, firmAdmin, today.plusDays(12), TaskStatus.TODO, TaskPriority.MEDIUM, null);
        task(nexusArb, "Review CloudSphere document production", "Assess completeness of the production set.",
                aishaCounsel, firmAdmin, today.minusDays(3), TaskStatus.BLOCKED, TaskPriority.HIGH, null);
        task(kapoor, "Draft interim maintenance application", "Prepare application with income affidavits.",
                priyaCounsel, firmAdmin, today.plusDays(2), TaskStatus.TODO, TaskPriority.HIGH, null);
        task(kapoor, "Summarise mediation session", "Circulate confidential settlement summary.",
                priyaCounsel, firmAdmin, today.minusDays(8), TaskStatus.DONE, TaskPriority.MEDIUM,
                today.minusDays(7).atTime(18, 0));
        task(greenleafCase, "Complete trademark search report", "Search the register for similar marks.",
                vikramCounsel, firmAdmin, today.plusDays(7), TaskStatus.TODO, TaskPriority.MEDIUM, null);
        task(auroraCase, "Review HR policy and disciplinary record", "Prepare chronology of events.",
                nehaCounsel, firmAdmin, today.plusDays(6), TaskStatus.IN_PROGRESS, TaskPriority.HIGH, null);
        task(deccanCase, "Prepare transfer pricing research memo", "Analyse comparable transactions.",
                vikramCounsel, firmAdmin, today.plusDays(20), TaskStatus.TODO, TaskPriority.MEDIUM, null);
        task(orionCase, "Update patent claim chart", "Incorporate expert comments on claims 1 to 7.",
                vikramCounsel, firmAdmin, today.plusDays(2), TaskStatus.IN_PROGRESS, TaskPriority.URGENT, null);
        task(orionCase, "Coordinate expert witness availability", "Confirm dates for the technical expert.",
                vikramCounsel, firmAdmin, today.plusDays(4), TaskStatus.TODO, TaskPriority.HIGH, null);
        task(karanCase, "Obtain guardian ad litem report", "Follow up with the court-appointed guardian.",
                priyaCounsel, firmAdmin, today.plusDays(8), TaskStatus.TODO, TaskPriority.HIGH, null);
        task(sunriseCase, "Complete legal due diligence checklist", "Consolidate corporate and employment findings.",
                aishaCounsel, firmAdmin, today.plusDays(10), TaskStatus.IN_PROGRESS, TaskPriority.MEDIUM, null);
        task(sunriseCase, "Draft share purchase agreement", "Prepare first draft for partner review.",
                aishaCounsel, firmAdmin, today.plusDays(15), TaskStatus.TODO, TaskPriority.MEDIUM, null);
        task(vermaCase, "Prepare probate appeal compilations", "Compile judgment and grounds of appeal.",
                rohanCounsel, firmAdmin, today.plusDays(9), TaskStatus.TODO, TaskPriority.MEDIUM, null);

        Invoice invNexusOverdue = invoice(nexus, nexusArb, InvoiceStatus.OVERDUE, today.minusDays(31),
                today.minusDays(1), BigDecimal.ZERO,
                line("Arbitration preparation and procedural hearing", "12", "6500.00"),
                line("Document review and chronology", "8", "6500.00"),
                line("Tribunal correspondence", "4", "6500.00"));
        Invoice invOrionPartial = invoice(orionClient, orionCase, InvoiceStatus.PARTIALLY_PAID,
                today.minusDays(48), today.minusDays(18), new BigDecimal("100000.00"),
                line("Patent injunction hearing preparation", "20", "7500.00"),
                line("Technical expert coordination", "8", "7500.00"),
                line("Claim chart revision", "4", "7500.00"));
        Invoice invAurora = invoice(auroraClient, auroraCase, InvoiceStatus.ISSUED, today.minusDays(12),
                today.plusDays(18), BigDecimal.ZERO,
                line("Employment policy review", "10", "4200.00"),
                line("Draft statement of claim", "12", "4200.00"));
        Invoice invGreenleaf = invoice(greenleafClient, greenleafCase, InvoiceStatus.ISSUED, today.minusDays(7),
                today.plusDays(23), BigDecimal.ZERO,
                line("Trademark opposition drafting", "14", "5000.00"));
        Invoice invKapoorDraft = invoice(meera, kapoor, InvoiceStatus.DRAFT, today.minusDays(2),
                today.plusDays(28), BigDecimal.ZERO,
                line("Matrimonial petition and interim application", "10", "3800.00"),
                line("Court appearance", "2", "3800.00"));
        Invoice invNexusCurrent = invoice(nexus, nexusArb, InvoiceStatus.ISSUED, today.minusDays(1),
                today.plusDays(29), BigDecimal.ZERO,
                line("Evidentiary hearing preparation", "16", "6500.00"),
                line("Document production review", "8", "6500.00"));
        Invoice invSaanviPaid = invoice(saanviClient, saanviCase, InvoiceStatus.PAID, today.minusDays(83),
                today.minusDays(53), new BigDecimal("47200.00"),
                line("Lease review and title search", "8", "5000.00"));
        Invoice invDeccanOverdue = invoice(deccanClient, deccanCase, InvoiceStatus.OVERDUE, today.minusDays(119),
                today.minusDays(89), BigDecimal.ZERO,
                line("Tax appeal preparation", "10", "7500.00"),
                line("Valuation expert consultation", "1", "7600.00"));

        payment(invSaanviPaid, new BigDecimal("47200.00"), PaymentMethod.BANK_TRANSFER,
                today.minusDays(60).atTime(11, 30), "TXN-SAN-88231", finance,
                "Synthetic settlement received from client.");
        payment(invOrionPartial, new BigDecimal("100000.00"), PaymentMethod.BANK_TRANSFER,
                today.minusDays(20).atTime(15, 10), "TXN-ORI-44120", finance,
                "Part payment against patent litigation invoice.");

        Client[] revenueClients = {nexus, greenleafClient, auroraClient, orionClient, deccanClient, sunriseClient, nexus, greenleafClient, auroraClient};
        for (int i = 0; i < 9; i++) {
            LocalDate issued = today.minusMonths(9L - i).withDayOfMonth(5);
            BigDecimal total = new BigDecimal(85000 + (i * 11500));
            Invoice historical = invoice(revenueClients[i], null, InvoiceStatus.PAID, issued,
                    issued.plusDays(30), total,
                    line("Monthly retainer and advisory services", "1", total.toPlainString()));
            payment(historical, total, PaymentMethod.BANK_TRANSFER,
                    issued.plusDays(18).atTime(12, 0), "TXN-HIST-" + (1000 + i), finance,
                    "Synthetic historical retainer payment.");
        }

        expense(sharma, "Court fee for exhibit marking", ExpenseCategory.COURT_FEES,
                "1850.00", today.minusDays(5), assistant);
        expense(stateSethi, "Travel to Delhi District Court", ExpenseCategory.TRAVEL,
                "2400.00", today.minusDays(12), rohanUser);
        expense(nexusArb, "Tribunal filing and courier charges", ExpenseCategory.FILING,
                "15600.00", today.minusDays(33), assistant);
        expense(orionCase, "Independent expert consultation", ExpenseCategory.EXPERT_FEES,
                "85000.00", today.minusMonths(3), vikramUser);
        expense(auroraCase, "Document printing and binding", ExpenseCategory.OFFICE,
                "3200.00", today.minusDays(18), nehaUser);
        expense(deccanCase, "Valuation report procurement", ExpenseCategory.EXPERT_FEES,
                "60000.00", today.minusMonths(4), vikramUser);
        expense(karanCase, "Client meeting travel", ExpenseCategory.TRAVEL,
                "1800.00", today.minusDays(9), priyaUser);
        expense(sunriseCase, "Data room access and courier", ExpenseCategory.COURIER,
                "5400.00", today.minusDays(21), assistant);

        notification(admin, "Synthetic data loaded", "Demo firm data has been seeded for evaluation.",
                NotificationType.SYSTEM, NotificationChannel.IN_APP, false, "/dashboard");
        notification(admin, "Weekly firm review", "Outstanding invoices and active litigation require review.",
                NotificationType.SYSTEM, NotificationChannel.IN_APP, true, "/analytics");
        notification(aishaUser, "Hearing in 6 days", "Nexus Technologies arbitration document production hearing is scheduled.",
                NotificationType.HEARING_REMINDER, NotificationChannel.BOTH, false, "/hearings");
        notification(aishaUser, "Task blocked", "CloudSphere document production review is blocked pending client input.",
                NotificationType.TASK_ASSIGNED, NotificationChannel.IN_APP, false, "/tasks");
        notification(aishaUser, "Invoice overdue", "Invoice INV-2026-0001 for Nexus Technologies is overdue.",
                NotificationType.INVOICE, NotificationChannel.BOTH, false, "/billing");
        notification(rohanUser, "Hearing in 8 days", "State v. Vikram Sethi arguments on charge are listed.",
                NotificationType.HEARING_REMINDER, NotificationChannel.BOTH, false, "/hearings");
        notification(priyaUser, "Hearing in 2 days", "Meera Kapoor counselling report hearing is scheduled.",
                NotificationType.HEARING_REMINDER, NotificationChannel.BOTH, false, "/hearings");
        notification(priyaUser, "New task assigned", "Draft interim maintenance application is due in two days.",
                NotificationType.TASK_ASSIGNED, NotificationChannel.IN_APP, false, "/tasks");
        notification(vikramUser, "Critical hearing", "Orion Pharma expert evidence hearing is scheduled in 7 days.",
                NotificationType.HEARING_REMINDER, NotificationChannel.BOTH, false, "/hearings");
        notification(clientRajesh, "Case update", "Evidence has been admitted in your property dispute.",
                NotificationType.CASE_UPDATE, NotificationChannel.IN_APP, false, "/cases");
        notification(clientRajesh, "Hearing reminder", "Cross examination is scheduled at Delhi District Court.",
                NotificationType.HEARING_REMINDER, NotificationChannel.BOTH, false, "/hearings");
        notification(clientNexus, "Invoice issued", "Invoice INV-2026-0006 has been issued for arbitration work.",
                NotificationType.INVOICE, NotificationChannel.EMAIL, false, "/billing");
        notification(clientNexus, "Message from counsel", "Aisha Rahman sent an update on document production.",
                NotificationType.MESSAGE, NotificationChannel.IN_APP, true, "/messages");
        notification(finance, "Payment received", "INR 100,000 was recorded against Orion Pharma invoice.",
                NotificationType.INVOICE, NotificationChannel.IN_APP, true, "/billing");
        notification(finance, "Overdue invoice alert", "Two invoices are overdue and require follow up.",
                NotificationType.INVOICE, NotificationChannel.IN_APP, false, "/billing");

        message(clientRajesh, priyaUser, "Question about next hearing",
                "Hello, could you confirm the date and time for the next cross examination?",
                false, now.minusDays(2));
        message(priyaUser, clientRajesh, "Re: Question about next hearing",
                "The cross examination is listed in two weeks. Our office will share a preparation note.",
                true, now.minusDays(2).plusHours(3));
        message(clientNexus, aishaUser, "Arbitration document production",
                "We have uploaded the remaining production documents. Please confirm receipt.",
                false, now.minusDays(1));
        message(aishaUser, clientNexus, "Re: Arbitration document production",
                "Received. The team is reviewing completeness before the next hearing.",
                false, now.minusHours(20));
        message(finance, firmAdmin, "Monthly billing reconciliation",
                "The October reconciliation is ready for review. Two invoices remain outstanding.",
                true, now.minusDays(4));
        message(aishaUser, rohanUser, "Coverage for next week",
                "Could you cover the Sethi hearing if I am in the arbitration session?",
                true, now.minusDays(3));

        communication(rajesh, CommunicationChannel.MEETING, "Client conference on evidence",
                "Discussed exhibit marking and anticipated cross examination.", now.minusDays(6), priyaUser);
        communication(nexus, CommunicationChannel.EMAIL, "Arbitration production update",
                "Client confirmed upload of remaining production documents.", now.minusDays(1), aishaUser);
        communication(meera, CommunicationChannel.PHONE, "Interim maintenance update",
                "Explained the order and next counselling date.", now.minusDays(5), priyaUser);
        communication(greenleafClient, CommunicationChannel.MEETING, "Trademark strategy review",
                "Reviewed survey findings and opposition evidence.", now.minusDays(9), vikramUser);
        communication(auroraClient, CommunicationChannel.EMAIL, "Employment policy clarification",
                "Requested additional HR records and disciplinary minutes.", now.minusDays(3), nehaUser);
        communication(saanviClient, CommunicationChannel.PORTAL, "Lease document request",
                "Requested rent receipts and renewal correspondence through the client portal.",
                now.minusDays(12), assistant);
        communication(deccanClient, CommunicationChannel.LETTER, "Valuation report request",
                "Formal request issued to the client for the pending valuation report.", now.minusDays(22), vikramUser);
        communication(nexus, CommunicationChannel.PORTAL, "Invoice query resolved",
                "Finance team confirmed receipt of part payment and updated the ledger.",
                now.minusDays(10), finance);

        audit(admin, "LOGIN", "User", "1", "Successful login from trusted device.", now.minusHours(2));
        audit(firmAdmin, "CLIENT_CREATED", "Client", "2",
                "Created corporate client Nexus Technologies Pvt Ltd.", now.minusYears(3));
        audit(aishaUser, "CASE_OPENED", "LegalCase", "3",
                "Opened arbitration matter for Nexus Technologies.", now.minusMonths(15));
        audit(finance, "INVOICE_ISSUED", "Invoice", "1",
                "Issued invoice INV-2026-0001 for arbitration work.", now.minusDays(31));
        audit(priyaUser, "DOCUMENT_UPLOADED", "Document", "1",
                "Uploaded case summary for Sharma property dispute.", now.minusMonths(8));
        audit(rohanUser, "EVIDENCE_SUBMITTED", "Evidence", "1",
                "Submitted site photographs in Sharma matter.", now.minusMonths(6));
        audit(finance, "PAYMENT_RECORDED", "Payment", "1",
                "Recorded bank transfer against Saanvi invoice.", now.minusDays(60));
        audit(vikramUser, "DOCUMENT_PREVIEWED", "Document", "16",
                "Previewed patent specification for Orion Pharma.", now.minusMonths(4));
        audit(admin, "USER_ROLE_UPDATED", "User", "9",
                "Reviewed finance officer permissions.", now.minusDays(15));
        audit(firmAdmin, "CASE_STATUS_CHANGED", "LegalCase", "11",
                "Bluewave arbitration moved to judgment.", now.minusMonths(7));
        audit(aishaUser, "MESSAGE_SENT", "Message", "4",
                "Replied to Nexus Technologies on document production.", now.minusHours(20));
        audit(assistant, "DUE_DILIGENCE_UPDATED", "LegalCase", "14",
                "Updated acquisition checklist for Sunrise Hospitality.", now.minusDays(8));

        login("admin@legalcasex.com", true, "127.0.0.1", "Mozilla/5.0 Chrome/131", null, now.minusHours(2));
        login("aisha.rahman@legalcasex.com", true, "10.20.1.14", "Mozilla/5.0 Edge/130", null, now.minusHours(5));
        login("finance@legalcasex.com", true, "10.20.1.22", "Mozilla/5.0 Chrome/131", null, now.minusHours(8));
        login("client@legalcasex.com", true, "49.36.88.11", "Mozilla/5.0 Safari/605", null, now.minusDays(2));
        login("corporate@legalcasex.com", true, "49.36.90.24", "Mozilla/5.0 Chrome/130", null, now.minusDays(5));
        login("unknown@example.com", false, "103.21.58.9", "curl/8.4", "Invalid credentials", now.minusDays(1));
        login("rohan.mehta@legalcasex.com", false, "10.20.1.18", "Mozilla/5.0 Firefox/132",
                "Incorrect password", now.minusDays(3));
        login("priya.nair@legalcasex.com", true, "10.20.1.19", "Mozilla/5.0 Chrome/129", null, now.minusDays(3));

        log.info("LegalCaseX synthetic demo data seeded: {} users, {} clients, {} cases, {} invoices",
                userRepository.count(), clientRepository.count(), caseRepository.count(),
                invoiceRepository.count());
    }

    private User user(String email, String password, String fullName, Role role, String designation,
                      String phone, LocalDateTime lastLogin) {
        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setFullName(fullName);
        user.setRole(role);
        user.setDesignation(designation);
        user.setPhone(phone);
        user.setEnabled(true);
        user.setLastLoginAt(lastLogin.toInstant(ZoneOffset.UTC));
        return userRepository.save(user);
    }

    private Lawyer lawyer(User user, String barNumber, int yearsExperience, String hourlyRate, String bio,
                          Set<String> specializations, AvailabilityStatus availability, int maxActiveCases,
                          String officeLocation, LocalDate joinedDate) {
        Lawyer lawyer = new Lawyer();
        lawyer.setUser(user);
        lawyer.setBarNumber(barNumber);
        lawyer.setYearsExperience(yearsExperience);
        lawyer.setHourlyRate(new BigDecimal(hourlyRate));
        lawyer.setBio(bio);
        lawyer.setSpecializations(new LinkedHashSet<>(specializations));
        lawyer.setAvailability(availability);
        lawyer.setMaxActiveCases(maxActiveCases);
        lawyer.setOfficeLocation(officeLocation);
        lawyer.setJoinedDate(joinedDate);
        return lawyerRepository.save(lawyer);
    }

    private Court court(String code, String name, String type, String jurisdiction, String address,
                        String city, String state, String phone, String judgeName) {
        Court court = new Court();
        court.setCourtCode(code);
        court.setName(name);
        court.setCourtType(type);
        court.setJurisdiction(jurisdiction);
        court.setAddress(address);
        court.setCity(city);
        court.setState(state);
        court.setContactNumber(phone);
        court.setJudgeName(judgeName);
        court.setActive(true);
        return courtRepository.save(court);
    }

    private Client client(String code, ClientType type, String name, String contactPerson, String email,
                          String phone, String address, String city, String state, String postalCode,
                          String taxId, User user, Lawyer assignedLawyer, User createdBy, LocalDate onboarded) {
        Client client = new Client();
        client.setClientCode(code);
        client.setType(type);
        client.setStatus(ClientStatus.ACTIVE);
        client.setName(name);
        client.setContactPerson(contactPerson);
        client.setEmail(email);
        client.setPhone(phone);
        client.setAddressLine1(address);
        client.setCity(city);
        client.setState(state);
        client.setPostalCode(postalCode);
        client.setCountry("India");
        client.setTaxId(taxId);
        client.setUser(user);
        client.setAssignedLawyer(assignedLawyer);
        client.setCreatedBy(createdBy);
        client.setOnboardedDate(onboarded);
        client.setNotes("Synthetic demo client record. No real client relationship exists.");
        return clientRepository.save(client);
    }

    private LegalCase legalCase(String title, CaseCategory category, CaseType type, CaseStatus status,
                                CasePriority priority, Client client, Lawyer leadLawyer, Court court,
                                String opposingParty, String opposingContact, String opposingCounsel,
                                LocalDate filingDate, LocalDate closingDate, String description, User createdBy) {
        caseSequence++;
        LegalCase legalCase = new LegalCase();
        legalCase.setCaseNumber("LCX-" + filingDate.getYear() + "-" + String.format("%05d", caseSequence));
        legalCase.setTitle(title);
        legalCase.setCategory(category);
        legalCase.setType(type);
        legalCase.setStatus(status);
        legalCase.setPriority(priority);
        legalCase.setClient(client);
        legalCase.setLeadLawyer(leadLawyer);
        legalCase.setCourt(court);
        legalCase.setOpposingPartyName(opposingParty);
        legalCase.setOpposingPartyContact(opposingContact);
        legalCase.setOpposingCounsel(opposingCounsel);
        legalCase.setFilingDate(filingDate);
        legalCase.setClosingDate(closingDate);
        legalCase.setDescription(description);
        legalCase.setNotes("Synthetic litigation record for demonstration and testing only.");
        legalCase.setCreatedBy(createdBy);
        return caseRepository.save(legalCase);
    }

    private Hearing hearing(LegalCase legalCase, Court court, LocalDateTime hearingDate, String purpose,
                            HearingStatus status, String outcome, LocalDateTime nextHearingDate,
                            boolean reminderSent, User createdBy, LocalDate seedDate) {
        Hearing hearing = new Hearing();
        hearing.setLegalCase(legalCase);
        hearing.setCourt(court);
        hearing.setHearingDate(hearingDate);
        hearing.setPurpose(purpose);
        hearing.setStatus(status);
        hearing.setOutcome(outcome);
        hearing.setNextHearingDate(nextHearingDate);
        hearing.setReminderSent(reminderSent);
        hearing.setNotes("Synthetic hearing entry for demonstration.");
        hearing.setCreatedBy(createdBy);
        return hearingRepository.save(hearing);
    }

    private void scheduleNextHearing(LegalCase legalCase) {
        hearingRepository.findFirstByLegalCaseIdAndStatusAndHearingDateAfterOrderByHearingDateAsc(
                        legalCase.getId(), HearingStatus.SCHEDULED, LocalDateTime.now())
                .ifPresent(hearing -> {
                    legalCase.setNextHearingDate(hearing.getHearingDate());
                    caseRepository.save(legalCase);
                });
    }

    private void createTimeline(LegalCase legalCase, String action, String description, User actor,
                                LocalDateTime occurredAt) {
        CaseTimeline timeline = new CaseTimeline();
        timeline.setLegalCase(legalCase);
        timeline.setAction(action);
        timeline.setDescription(description);
        timeline.setActor(actor);
        timeline.setActorName(actor.getFullName());
        timeline.setOccurredAt(occurredAt.toInstant(ZoneOffset.UTC));
        caseTimelineRepository.save(timeline);
    }

    private LegalDocument document(LegalCase legalCase, DocumentCategory category,
                                   DocumentAccessLevel accessLevel, String fileName, String description,
                                   User uploader, String content) {
        StoredFile stored = storageService.storeBytes(content.getBytes(StandardCharsets.UTF_8),
                fileName, "text/plain", "documents");
        LegalDocument document = new LegalDocument();
        document.setLegalCase(legalCase);
        document.setClient(legalCase.getClient());
        document.setCategory(category);
        document.setAccessLevel(accessLevel);
        document.setFileName(stored.fileName());
        document.setOriginalName(stored.originalName());
        document.setContentType(stored.contentType());
        document.setSizeBytes(stored.sizeBytes());
        document.setStoragePath(stored.relativePath());
        document.setChecksum(stored.checksum());
        document.setCurrentVersion(1);
        document.setDescription(description);
        document.setUploadedBy(uploader);
        documentRepository.save(document);
        DocumentVersion version = new DocumentVersion();
        version.setDocument(document);
        version.setVersionNumber(1);
        version.setFileName(stored.fileName());
        version.setOriginalName(stored.originalName());
        version.setContentType(stored.contentType());
        version.setSizeBytes(stored.sizeBytes());
        version.setStoragePath(stored.relativePath());
        version.setChecksum(stored.checksum());
        version.setNotes("Initial synthetic version");
        version.setUploadedBy(uploader);
        documentVersionRepository.save(version);
        return document;
    }

    private void versionTwo(LegalDocument document, String notes, User uploader, String content) {
        StoredFile stored = storageService.storeBytes(content.getBytes(StandardCharsets.UTF_8),
                document.getOriginalName(), "text/plain", "documents");
        int nextVersion = document.getCurrentVersion() + 1;
        DocumentVersion version = new DocumentVersion();
        version.setDocument(document);
        version.setVersionNumber(nextVersion);
        version.setFileName(stored.fileName());
        version.setOriginalName(stored.originalName());
        version.setContentType(stored.contentType());
        version.setSizeBytes(stored.sizeBytes());
        version.setStoragePath(stored.relativePath());
        version.setChecksum(stored.checksum());
        version.setNotes(notes);
        version.setUploadedBy(uploader);
        documentVersionRepository.save(version);
        document.setCurrentVersion(nextVersion);
        document.setFileName(stored.fileName());
        document.setContentType(stored.contentType());
        document.setSizeBytes(stored.sizeBytes());
        document.setStoragePath(stored.relativePath());
        document.setChecksum(stored.checksum());
        documentRepository.save(document);
    }

    private void accessLog(LegalDocument document, User user, String action, LocalDateTime occurredAt) {
        DocumentAccessLog accessLog = new DocumentAccessLog();
        accessLog.setDocument(document);
        accessLog.setUser(user);
        accessLog.setAction(action);
        accessLog.setIpAddress("10.20.1.5");
        accessLog.setOccurredAt(occurredAt.toInstant(ZoneOffset.UTC));
        documentAccessLogRepository.save(accessLog);
    }

    private Evidence evidence(LegalCase legalCase, EvidenceCategory category, EvidenceStatus status,
                              String title, String description, LocalDate collectedDate,
                              LocalDate submittedDate, String location, User registeredBy, User submittedBy,
                              String syntheticPath, String content) {
        evidenceSequence++;
        Evidence evidence = new Evidence();
        evidence.setEvidenceCode("EV-" + LocalDate.now().getYear() + "-"
                + String.format("%04d", evidenceSequence));
        evidence.setLegalCase(legalCase);
        evidence.setCategory(category);
        evidence.setStatus(status);
        evidence.setTitle(title);
        evidence.setDescription(description);
        evidence.setCollectedDate(collectedDate);
        evidence.setSubmittedDate(submittedDate);
        evidence.setLocation(location);
        evidence.setRegisteredBy(registeredBy);
        evidence.setSubmittedBy(submittedBy);
        evidence.setNotes("Synthetic evidence record for demonstration only.");
        if (content != null) {
            StoredFile stored = storageService.storeBytes(content.getBytes(StandardCharsets.UTF_8),
                    syntheticPath.replace("documents/", ""), "text/plain", "evidence");
            evidence.setFileName(stored.fileName());
            evidence.setOriginalName(stored.originalName());
            evidence.setContentType(stored.contentType());
            evidence.setSizeBytes(stored.sizeBytes());
            evidence.setStoragePath(stored.relativePath());
            evidence.setChecksum(stored.checksum());
        }
        return evidenceRepository.save(evidence);
    }

    private void custody(Evidence evidence, String action, String notes, User actor, LocalDate occurredAt) {
        EvidenceCustodyLog log = new EvidenceCustodyLog();
        log.setEvidence(evidence);
        log.setAction(action);
        log.setNotes(notes);
        log.setIpAddress("10.20.1.5");
        log.setActor(actor);
        log.setOccurredAt(occurredAt.atTime(10, 0).toInstant(ZoneOffset.UTC));
        evidenceCustodyLogRepository.save(log);
    }

    private void task(LegalCase legalCase, String title, String description, Lawyer assignedTo, User createdBy,
                      LocalDate dueDate, TaskStatus status, TaskPriority priority, LocalDateTime completedAt) {
        Task task = new Task();
        task.setLegalCase(legalCase);
        task.setTitle(title);
        task.setDescription(description);
        task.setAssignedTo(assignedTo);
        task.setCreatedBy(createdBy);
        task.setDueDate(dueDate.atTime(18, 0));
        task.setStatus(status);
        task.setPriority(priority);
        task.setCompletedAt(completedAt == null ? null : completedAt.toInstant(ZoneOffset.UTC));
        task.setAlertSent(status == TaskStatus.TODO && dueDate.isBefore(LocalDate.now()));
        taskRepository.save(task);
    }

    private Invoice invoice(Client client, LegalCase legalCase, InvoiceStatus status, LocalDate issuedDate,
                            LocalDate dueDate, BigDecimal amountPaid, LineSpec... lines) {
        invoiceSequence++;
        Invoice invoice = new Invoice();
        invoice.setInvoiceNumber("INV-" + issuedDate.getYear() + "-" + String.format("%04d", invoiceSequence));
        invoice.setClient(client);
        invoice.setLegalCase(legalCase);
        invoice.setIssuedDate(issuedDate);
        invoice.setDueDate(dueDate);
        invoice.setNotes("Synthetic invoice for enterprise demo purposes only.");
        invoice.setCreatedBy(userRepository.findByEmailIgnoreCase("finance@legalcasex.com").orElseThrow());
        BigDecimal subtotal = BigDecimal.ZERO;
        for (LineSpec line : lines) {
            BigDecimal quantity = new BigDecimal(line.quantity);
            BigDecimal unitPrice = new BigDecimal(line.unitPrice);
            BigDecimal amount = quantity.multiply(unitPrice).setScale(2, RoundingMode.HALF_UP);
            InvoiceLineItem item = new InvoiceLineItem();
            item.setDescription(line.description);
            item.setQuantity(quantity);
            item.setUnitPrice(unitPrice);
            item.setAmount(amount);
            invoice.addLineItem(item);
            subtotal = subtotal.add(amount);
        }
        subtotal = subtotal.setScale(2, RoundingMode.HALF_UP);
        BigDecimal taxAmount = subtotal.multiply(GST_RATE)
                .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
        BigDecimal total = subtotal.add(taxAmount).setScale(2, RoundingMode.HALF_UP);
        BigDecimal paid = amountPaid.min(total).setScale(2, RoundingMode.HALF_UP);
        invoice.setSubtotal(subtotal);
        invoice.setTaxRate(GST_RATE);
        invoice.setTaxAmount(taxAmount);
        invoice.setTotal(total);
        invoice.setAmountPaid(paid);
        invoice.setBalance(total.subtract(paid).setScale(2, RoundingMode.HALF_UP));
        invoice.setStatus(status);
        return invoiceRepository.save(invoice);
    }

    private Payment payment(Invoice invoice, BigDecimal amount, PaymentMethod method, LocalDateTime paidAt,
                            String transactionRef, User recordedBy, String notes) {
        paymentSequence++;
        Payment payment = new Payment();
        payment.setPaymentReference("PAY-" + paidAt.getYear() + "-" + String.format("%04d", paymentSequence));
        payment.setInvoice(invoice);
        payment.setAmount(amount);
        payment.setMethod(method);
        payment.setStatus(PaymentStatus.COMPLETED);
        payment.setPaidAt(paidAt.toInstant(ZoneOffset.UTC));
        payment.setTransactionRef(transactionRef);
        payment.setNotes(notes);
        payment.setRecordedBy(recordedBy);
        return paymentRepository.save(payment);
    }

    private void expense(LegalCase legalCase, String description, ExpenseCategory category, String amount,
                         LocalDate incurredDate, User recordedBy) {
        Expense expense = new Expense();
        expense.setLegalCase(legalCase);
        expense.setDescription(description);
        expense.setCategory(category);
        expense.setAmount(new BigDecimal(amount));
        expense.setIncurredDate(incurredDate);
        expense.setRecordedBy(recordedBy);
        expenseRepository.save(expense);
    }

    private void notification(User user, String title, String message, NotificationType type,
                              NotificationChannel channel, boolean read, String link) {
        Notification notification = new Notification();
        notification.setUser(user);
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setType(type);
        notification.setChannel(channel);
        notification.setRead(read);
        notification.setLink(link);
        notificationRepository.save(notification);
    }

    private void message(User sender, User recipient, String subject, String body, boolean read,
                         LocalDateTime sentAt) {
        Message message = new Message();
        message.setSender(sender);
        message.setRecipient(recipient);
        message.setSubject(subject);
        message.setBody(body);
        message.setRead(read);
        message.setSentAt(sentAt.toInstant(ZoneOffset.UTC));
        messageRepository.save(message);
    }

    private void communication(Client client, CommunicationChannel channel, String subject, String summary,
                               LocalDateTime occurredAt, User recordedBy) {
        CommunicationLog log = new CommunicationLog();
        log.setClient(client);
        log.setChannel(channel);
        log.setSubject(subject);
        log.setSummary(summary);
        log.setOccurredAt(occurredAt.toInstant(ZoneOffset.UTC));
        log.setRecordedBy(recordedBy);
        communicationLogRepository.save(log);
    }

    private void audit(User user, String action, String entityType, String entityId, String details,
                       LocalDateTime occurredAt) {
        AuditLog auditLog = new AuditLog();
        auditLog.setUserId(user.getId());
        auditLog.setUserEmail(user.getEmail());
        auditLog.setAction(action);
        auditLog.setEntityType(entityType);
        auditLog.setEntityId(entityId);
        auditLog.setDetails(details);
        auditLog.setIpAddress("10.20.1.5");
        auditLog.setOccurredAt(occurredAt.toInstant(ZoneOffset.UTC));
        auditLogRepository.save(auditLog);
    }

    private void login(String email, boolean success, String ipAddress, String userAgent, String reason,
                       LocalDateTime occurredAt) {
        LoginHistory history = new LoginHistory();
        history.setEmail(email);
        history.setSuccess(success);
        history.setIpAddress(ipAddress);
        history.setUserAgent(userAgent);
        history.setReason(reason);
        history.setOccurredAt(occurredAt.toInstant(ZoneOffset.UTC));
        loginHistoryRepository.save(history);
    }

    private static LocalDateTime dateTime(LocalDate date, int hour, int minute) {
        return LocalDateTime.of(date, LocalTime.of(hour, minute));
    }

    private static LineSpec line(String description, String quantity, String unitPrice) {
        return new LineSpec(description, quantity, unitPrice);
    }

    private record LineSpec(String description, String quantity, String unitPrice) {
    }
}