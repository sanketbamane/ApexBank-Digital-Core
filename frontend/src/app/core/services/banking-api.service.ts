import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable, map } from 'rxjs';
import { environment } from '../../../environments/environment';
import {
  AccountLedgerEntry,
  AdminDashboardSummary,
  ApiResponse,
  BankAccount,
  CustomerProfile,
  EligibilityResponse,
  FraudAlert,
  KycDocument,
  LoanApplication,
  LoanRepayment,
  PageResponse,
  PaymentTransaction
} from '../models/banking.models';

export interface PageQuery {
  page?: number;
  size?: number;
  sortBy?: string;
  sortDir?: 'asc' | 'desc';
  search?: string;
  [key: string]: string | number | undefined;
}

@Injectable({ providedIn: 'root' })
export class BankingApiService {
  private readonly http = inject(HttpClient);
  private readonly api = environment.apiBaseUrl;

  private buildParams(query: PageQuery): HttpParams {
    let params = new HttpParams();
    Object.entries(query).forEach(([k, v]) => {
      if (v !== undefined && v !== null && v !== '') {
        params = params.set(k, String(v));
      }
    });
    return params;
  }

  // --- Customers ---
  listCustomers(query: PageQuery): Observable<PageResponse<CustomerProfile>> {
    return this.http
      .get<ApiResponse<PageResponse<CustomerProfile>>>(`${this.api}/customers`, { params: this.buildParams(query) })
      .pipe(map((r) => r.data));
  }

  getCustomer(id: number): Observable<CustomerProfile> {
    return this.http.get<ApiResponse<CustomerProfile>>(`${this.api}/customers/${id}`).pipe(map((r) => r.data));
  }

  updateCustomer(id: number, payload: Partial<CustomerProfile>): Observable<CustomerProfile> {
    return this.http.put<ApiResponse<CustomerProfile>>(`${this.api}/customers/${id}`, payload).pipe(map((r) => r.data));
  }

  uploadKycDocument(customerId: number, documentType: string, documentNumber: string, file: File): Observable<KycDocument> {
    const formData = new FormData();
    formData.append('documentType', documentType);
    formData.append('documentNumber', documentNumber);
    formData.append('file', file);
    return this.http
      .post<ApiResponse<KycDocument>>(`${this.api}/customers/${customerId}/kyc-documents`, formData)
      .pipe(map((r) => r.data));
  }

  verifyKyc(customerId: number, status: string, remarks: string): Observable<CustomerProfile> {
    return this.http
      .patch<ApiResponse<CustomerProfile>>(`${this.api}/customers/${customerId}/kyc-verify`, { status, remarks })
      .pipe(map((r) => r.data));
  }

  decideOnboarding(customerId: number, status: string, remarks: string): Observable<CustomerProfile> {
    return this.http
      .patch<ApiResponse<CustomerProfile>>(`${this.api}/customers/${customerId}/onboarding`, { status, remarks })
      .pipe(map((r) => r.data));
  }

  // --- Accounts ---
  listAccounts(query: PageQuery): Observable<PageResponse<BankAccount>> {
    return this.http
      .get<ApiResponse<PageResponse<BankAccount>>>(`${this.api}/accounts`, { params: this.buildParams(query) })
      .pipe(map((r) => r.data));
  }

  createAccount(payload: { accountType: string; initialDeposit: number; customerId?: number }): Observable<BankAccount> {
    return this.http.post<ApiResponse<BankAccount>>(`${this.api}/accounts`, payload).pipe(map((r) => r.data));
  }

  transferFunds(payload: {
    sourceAccountNumber: string;
    destinationAccountNumber: string;
    amount: number;
    remarks?: string;
  }): Observable<unknown> {
    return this.http.post<ApiResponse<unknown>>(`${this.api}/accounts/transfer`, payload).pipe(map((r) => r.data));
  }

  getAccountLedger(accountNumber: string, query: PageQuery): Observable<PageResponse<AccountLedgerEntry>> {
    return this.http
      .get<ApiResponse<PageResponse<AccountLedgerEntry>>>(`${this.api}/accounts/${accountNumber}/ledger`, {
        params: this.buildParams(query)
      })
      .pipe(map((r) => r.data));
  }

  // --- Loans ---
  previewEligibility(payload: Record<string, unknown>): Observable<EligibilityResponse> {
    return this.http
      .post<ApiResponse<EligibilityResponse>>(`${this.api}/loans/eligibility-preview`, payload)
      .pipe(map((r) => r.data));
  }

  applyLoan(payload: Record<string, unknown>): Observable<LoanApplication> {
    return this.http.post<ApiResponse<LoanApplication>>(`${this.api}/loans`, payload).pipe(map((r) => r.data));
  }

  listLoans(query: PageQuery): Observable<PageResponse<LoanApplication>> {
    return this.http
      .get<ApiResponse<PageResponse<LoanApplication>>>(`${this.api}/loans`, { params: this.buildParams(query) })
      .pipe(map((r) => r.data));
  }

  decideLoan(loanId: number, status: string, approvedAmount?: number, remarks?: string): Observable<LoanApplication> {
    return this.http
      .patch<ApiResponse<LoanApplication>>(`${this.api}/loans/${loanId}/decision`, { status, approvedAmount, remarks })
      .pipe(map((r) => r.data));
  }

  getLoanRepayments(loanId: number): Observable<LoanRepayment[]> {
    return this.http
      .get<ApiResponse<LoanRepayment[]>>(`${this.api}/loans/${loanId}/repayments`)
      .pipe(map((r) => r.data));
  }

  payInstallment(loanId: number, installmentId: number): Observable<LoanRepayment> {
    return this.http
      .post<ApiResponse<LoanRepayment>>(`${this.api}/loans/${loanId}/repayments/${installmentId}/pay`, {})
      .pipe(map((r) => r.data));
  }

  // --- Transactions (NEFT / RTGS / IMPS) ---
  initiateTransaction(payload: Record<string, unknown>): Observable<PaymentTransaction> {
    return this.http
      .post<ApiResponse<PaymentTransaction>>(`${this.api}/transactions`, payload)
      .pipe(map((r) => r.data));
  }

  listTransactions(query: PageQuery): Observable<PageResponse<PaymentTransaction>> {
    return this.http
      .get<ApiResponse<PageResponse<PaymentTransaction>>>(`${this.api}/transactions`, { params: this.buildParams(query) })
      .pipe(map((r) => r.data));
  }

  retryTransaction(transactionRef: string): Observable<PaymentTransaction> {
    return this.http
      .post<ApiResponse<PaymentTransaction>>(`${this.api}/transactions/${transactionRef}/retry`, {})
      .pipe(map((r) => r.data));
  }

  // --- Fraud Alerts ---
  listFraudAlerts(query: PageQuery): Observable<PageResponse<FraudAlert>> {
    return this.http
      .get<ApiResponse<PageResponse<FraudAlert>>>(`${this.api}/fraud/alerts`, { params: this.buildParams(query) })
      .pipe(map((r) => r.data));
  }

  resolveFraudAlert(id: number, status: string, remarks: string): Observable<FraudAlert> {
    return this.http
      .patch<ApiResponse<FraudAlert>>(`${this.api}/fraud/alerts/${id}/resolve`, { status, remarks })
      .pipe(map((r) => r.data));
  }

  // --- Admin Dashboard ---
  getAdminDashboard(): Observable<AdminDashboardSummary> {
    return this.http
      .get<ApiResponse<AdminDashboardSummary>>(`${this.api}/admin/dashboard`)
      .pipe(map((r) => r.data));
  }
}
