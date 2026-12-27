export interface ApiResponse<T> {
  success: boolean;
  message: string;
  data: T;
  errorCode?: string;
  validationErrors?: Record<string, string>;
  timestamp: string;
}

export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  last: boolean;
}

export type UserRole = 'ROLE_CUSTOMER' | 'ROLE_LOAN_OFFICER' | 'ROLE_ADMIN';

export interface AuthUser {
  token: string;
  userId: number;
  customerId?: number;
  email: string;
  fullName: string;
  role: UserRole;
  kycStatus: string;
  onboardingStatus: string;
}

export interface CustomerProfile {
  id: number;
  userId: number;
  cifNumber: string;
  fullName: string;
  email: string;
  phone: string;
  dateOfBirth?: string;
  panNumber?: string;
  aadhaarLast4?: string;
  address?: string;
  employmentType?: string;
  annualIncome?: number;
  creditScore: number;
  kycStatus: 'PENDING' | 'SUBMITTED' | 'VERIFIED' | 'REJECTED';
  onboardingStatus: 'PENDING_APPROVAL' | 'APPROVED' | 'REJECTED';
  reviewRemarks?: string;
  createdAt: string;
  kycDocuments?: KycDocument[];
}

export interface KycDocument {
  id: number;
  customerId: number;
  documentType: string;
  documentNumber: string;
  fileName: string;
  contentType: string;
  fileSize: number;
  verificationStatus: string;
  remarks?: string;
  createdAt: string;
}

export interface BankAccount {
  id: number;
  accountNumber: string;
  ifscCode: string;
  customerId: number;
  accountType: 'SAVINGS' | 'CURRENT';
  balance: number;
  currency: string;
  status: 'ACTIVE' | 'FROZEN' | 'CLOSED';
  dailyTransferLimit: number;
  createdAt: string;
}

export interface AccountLedgerEntry {
  id: number;
  accountNumber: string;
  transactionRef: string;
  entryType: 'CREDIT' | 'DEBIT';
  amount: number;
  balanceAfter: number;
  description: string;
  counterpartyAccount?: string;
  paymentRail: string;
  createdAt: string;
}

export interface LoanApplication {
  id: number;
  loanNumber: string;
  customerId: number;
  loanType: 'PERSONAL' | 'HOME' | 'BUSINESS';
  requestedAmount: number;
  approvedAmount?: number;
  tenureMonths: number;
  interestRate: number;
  emiAmount: number;
  creditScore: number;
  annualIncome: number;
  existingMonthlyDebt: number;
  eligibilityMaxAmount: number;
  eligibilityStatus: string;
  status: 'APPLIED' | 'UNDER_REVIEW' | 'APPROVED' | 'REJECTED' | 'DISBURSED' | 'CLOSED';
  remarks?: string;
  createdAt: string;
}

export interface EligibilityResponse {
  eligible: boolean;
  eligibilityStatus: string;
  maxEligibleAmount: number;
  recommendedInterestRate: number;
  estimatedEmi: number;
  totalPayable: number;
  totalInterest: number;
  creditRiskBand: string;
  remarks: string;
}

export interface LoanRepayment {
  id: number;
  loanId: number;
  installmentNumber: number;
  dueDate: string;
  emiAmount: number;
  principalComponent: number;
  interestComponent: number;
  remainingBalance: number;
  status: 'PENDING' | 'PAID' | 'OVERDUE';
  paidDate?: string;
}

export interface PaymentTransaction {
  id: number;
  transactionRef: string;
  customerId: number;
  sourceAccountNumber: string;
  destinationAccountNumber: string;
  destinationIfsc: string;
  beneficiaryName: string;
  paymentRail: 'NEFT' | 'RTGS' | 'IMPS';
  amount: number;
  currency: string;
  status: 'INITIATED' | 'PROCESSING' | 'SETTLED' | 'FAILED' | 'FLAGGED';
  remarks?: string;
  failureReason?: string;
  retryCount: number;
  createdAt: string;
}

export interface FraudAlert {
  id: number;
  alertCode: string;
  transactionRef: string;
  customerId: number;
  sourceAccountNumber: string;
  amount: number;
  paymentRail: string;
  riskScore: number;
  riskLevel: 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';
  triggeredRules: string;
  status: 'OPEN' | 'UNDER_INVESTIGATION' | 'CONFIRMED_FRAUD' | 'FALSE_POSITIVE';
  resolutionRemarks?: string;
  createdAt: string;
}

export interface AdminDashboardSummary {
  customerStats: {
    totalCustomers: number;
    kycVerifiedCount: number;
    kycPendingCount: number;
    onboardingPendingCount: number;
    onboardingApprovedCount: number;
  };
  loanStats: {
    totalApplications: number;
    underReviewCount: number;
    approvedCount: number;
    rejectedCount: number;
    closedCount: number;
    totalApprovedPortfolio: number;
  };
  transactionStats: {
    totalTransactions: number;
    settledCount: number;
    failedCount: number;
    processingCount: number;
    totalSettledVolume: number;
    volumeByRail: Record<string, number>;
  };
  fraudStats: {
    totalAlerts: number;
    openAlerts: number;
    criticalAlerts: number;
    highRiskAlerts: number;
    confirmedFraudCount: number;
  };
}
