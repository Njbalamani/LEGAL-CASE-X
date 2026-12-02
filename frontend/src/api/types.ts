export type Role = 'SUPER_ADMIN' | 'FIRM_ADMIN' | 'ADVOCATE' | 'LEGAL_ASSISTANT' | 'CLIENT' | 'FINANCE_OFFICER'

export interface PageResponse<T> {
  content: T[]
  page: number
  size: number
  totalElements: number
  totalPages: number
  first: boolean
  last: boolean
}

export interface UserView {
  id: number
  email: string
  fullName: string
  role: Role
  phone?: string
  designation?: string
  clientId?: number
  lawyerId?: number
}

export interface LoginResponse {
  token: string
  tokenType: string
  expiresIn: number
  user: UserView
}

export interface Dashboard {
  totalCases: number
  activeCases: number
  closedCases: number
  pendingHearings: number
  hearingsToday: number
  totalClients: number
  activeClients: number
  totalLawyers: number
  availableLawyers: number
  openTasks: number
  overdueTasks: number
  totalInvoices: number
  unpaidInvoices: number
  totalRevenue: number
  outstandingAmount: number
  totalExpenses: number
  caseCategories: NameCount[]
  caseStatuses: NameCount[]
  monthlyRegistrations: MonthCount[]
  lawyerWorkload: LawyerWorkload[]
  monthlyRevenue: MonthAmount[]
}

export interface NameCount { name: string; count: number }
export interface MonthCount { month: string; count: number }
export interface MonthAmount { month: string; amount: number }
export interface LawyerWorkload {
  lawyerId: number; name: string; activeCases: number; capacity: number; utilizationPercent: number
}

export interface CaseRow {
  id: number
  caseNumber: string
  title: string
  category: string
  type: string
  status: string
  priority: string
  description?: string
  filingDate?: string
  closingDate?: string
  clientId: number
  clientName: string
  clientCode: string
  leadLawyerId?: number
  leadLawyerName?: string
  courtId?: number
  courtName?: string
  opposingPartyName?: string
  opposingPartyContact?: string
  opposingCounsel?: string
  nextHearingDate?: string
  notes?: string
  createdAt: string
  updatedAt: string
}

export interface TimelineRow {
  id: number; action: string; description?: string; actorName?: string; occurredAt: string
}

export interface ClientRow {
  id: number
  clientCode: string
  type: string
  status: string
  name: string
  contactPerson?: string
  email: string
  phone?: string
  alternatePhone?: string
  addressLine1?: string
  city?: string
  state?: string
  postalCode?: string
  country?: string
  taxId?: string
  notes?: string
  onboardedDate?: string
  userId?: number
  assignedLawyerId?: number
  assignedLawyerName?: string
  totalCases: number
  activeCases: number
  createdAt: string
}

export interface CommunicationRow {
  id: number; clientId: number; channel: string; subject: string; summary?: string
  occurredAt: string; recordedByName?: string
}

export interface LawyerRow {
  id: number
  userId: number
  fullName: string
  email: string
  phone?: string
  barNumber: string
  specializations: string[]
  yearsExperience: number
  hourlyRate?: number
  bio?: string
  availability: string
  maxActiveCases: number
  officeLocation?: string
  joinedDate?: string
  activeCases: number
  utilizationPercent: number
}

export interface HearingRow {
  id: number
  caseId: number
  caseNumber: string
  caseTitle: string
  clientId: number
  clientName: string
  lawyerId?: number
  lawyerName?: string
  courtId?: number
  courtName?: string
  hearingDate: string
  purpose: string
  status: string
  outcome?: string
  nextHearingDate?: string
  reminderSent: boolean
  notes?: string
}

export interface TaskRow {
  id: number
  title: string
  description?: string
  caseId?: number
  caseNumber?: string
  assignedLawyerId: number
  assignedLawyerName: string
  dueDate: string
  status: string
  priority: string
  completedAt?: string
  overdue: boolean
  createdByName?: string
  createdAt: string
}

export interface TaskDashboard {
  openTasks: number; overdueTasks: number; dueToday: number; completedToday: number
  today: TaskRow[]; overdue: TaskRow[]; upcoming: TaskRow[]
}

export interface DocumentRow {
  id: number
  caseId?: number
  caseNumber?: string
  clientId?: number
  clientName?: string
  category: string
  accessLevel: string
  fileName: string
  originalName: string
  contentType: string
  sizeBytes: number
  version: number
  description?: string
  checksum?: string
  uploadedByName?: string
  createdAt: string
}

export interface EvidenceRow {
  id: number
  evidenceCode: string
  caseId: number
  caseNumber: string
  caseTitle: string
  category: string
  status: string
  title: string
  description?: string
  collectedDate?: string
  submittedDate?: string
  location?: string
  originalName?: string
  contentType?: string
  sizeBytes: number
  checksum?: string
  notes?: string
  registeredByName?: string
  submittedByName?: string
  createdAt: string
}

export interface InvoiceRow {
  id: number
  invoiceNumber: string
  clientId: number
  clientName: string
  caseId?: number
  caseNumber?: string
  issuedDate?: string
  dueDate?: string
  status: string
  subtotal: number
  taxRate: number
  taxAmount: number
  total: number
  amountPaid: number
  balance: number
  notes?: string
  lineItems: { id: number; description: string; quantity: number; unitPrice: number; amount: number }[]
  overdue: boolean
}

export interface InvoiceSummary {
  totalInvoiced: number
  totalPaid: number
  outstanding: number
  totalExpenses: number
  draftCount: number
  issuedCount: number
  partiallyPaidCount: number
  paidCount: number
  overdueCount: number
  monthlyInvoiced: MonthAmount[]
}

export interface PaymentRow {
  id: number
  paymentReference: string
  invoiceId: number
  invoiceNumber: string
  clientName: string
  amount: number
  method: string
  status: string
  paidAt: string
  transactionRef?: string
  notes?: string
  recordedByName?: string
}

export interface NotificationRow {
  id: number; title: string; message: string; type: string; channel: string
  read: boolean; link?: string; createdAt: string
}

export interface ContactRow { id: number; fullName: string; email: string; role: Role }
export interface MessageRow {
  id: number; senderId: number; senderName: string; recipientId: number; recipientName: string
  subject: string; body: string; read: boolean; sentAt: string
}

export interface UserRow {
  id: number; email: string; fullName: string; phone?: string; designation?: string
  role: Role; enabled: boolean; lastLoginAt?: string; createdAt: string
  clientId?: number; lawyerId?: number
}

export interface CourtRow {
  id: number; courtCode: string; name: string; courtType: string; jurisdiction?: string
  address?: string; city?: string; state?: string; contactNumber?: string; judgeName?: string; active: boolean
}

export interface AuditRow {
  id: number; userId?: number; userEmail?: string; action: string; entityType?: string
  entityId?: string; details?: string; ipAddress?: string; occurredAt: string
}

export interface LoginHistoryRow {
  id: number; email: string; success: boolean; ipAddress?: string; userAgent?: string
  reason?: string; occurredAt: string
}
