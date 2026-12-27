# ApexBank — Digital Banking & Loan Management Platform (BFSI)

Enterprise-grade BFSI platform built with **Angular 17+**, **Java 17 / Spring Boot 3.2 Microservices**, **Apache Kafka**, **PostgreSQL**, **JWT RBAC Security**, **Docker**, **Kubernetes**, and **Jenkins**.

## Architecture

- **API Gateway (`8080`)**: Spring Cloud Gateway with edge JWT validation, CORS, and routing.
- **Customer Service (`8081`)**: Registration, JWT authentication, RBAC (`ROLE_CUSTOMER`, `ROLE_LOAN_OFFICER`, `ROLE_ADMIN`), KYC document upload, and onboarding approval workflow.
- **Account Service (`8082`)**: Savings & Current accounts, intra-bank fund transfers, paginated ledger statements, and Kafka settlement consumer.
- **Loan Service (`8083`)**: Personal, Home & Business loans, credit score & FOIR eligibility engine, EMI calculator, approval workflow, and repayment amortization schedule.
- **Transaction Service (`8084`)**: NEFT, RTGS (min ₹2,00,000), and IMPS (max ₹5,00,000) processing via Apache Kafka (`bfsi.transaction.initiated` → `bfsi.transaction.settled` / `bfsi.transaction.failed` / `bfsi.transaction.dlq`) with retry support.
- **Fraud Detection Service (`8085`)**: Real-time Kafka consumer applying risk scoring rules (high-value, IMPS high-ticket, velocity spike, round-amount structuring) and generating fraud alerts.
- **Admin Service (`8086`)**: Aggregates customer, loan, transaction, and fraud KPIs for the Executive Operations Dashboard.
- **Angular 17+ Frontend (`4200`)**: Standalone components, Angular Material UI, Reactive Forms, HTTP Interceptor, Route/Role Guards, RxJS, Server-side Pagination/Sorting/Filtering, and Chart.js analytics.

## Quick Start (Docker Compose)

```bash
docker compose up --build -d
```

- **Frontend UI**: `http://localhost:4200`
- **API Gateway**: `http://localhost:8080`

## Demo Credentials

| Role | Email | Password |
|------|-------|----------|
| Admin | `admin@apexbank.com` | `Admin@123` |
| Loan Officer | `officer@apexbank.com` | `Officer@123` |
| Customer (Verified) | `rahul.sharma@example.com` | `Customer@123` |
| Customer (Pending KYC) | `priya.nair@example.com` | `Customer@123` |
