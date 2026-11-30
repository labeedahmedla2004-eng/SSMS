# Smart Service Management System (SSMS)

## Complete Project Research, Requirements and AI Build Specification

**Document version:** 1.0\
**Status:** Project baseline / implementation-ready working
specification\
**Project type:** University project and real-business software\
**Platforms:** Responsive web application + mobile application\
**Business:** Appliance repair and plumbing services\
**Development approach:** Agile SDLC\
**Team size:** 4--5 members

------------------------------------------------------------------------

# PART A --- PROJECT OVERVIEW

## 1. Project identity

**Project title:** Development of an Integrated Appliance Repair and
Plumbing Service Management System.

**Short name:** Smart Service Management System (SSMS).

SSMS is a centralized business-management platform for an appliance
repair and plumbing services company. It connects customers,
administrators, managers, employed technicians, freelance technicians
and accountants through a shared backend and database.

## 2. Confirmed business requirements

These requirements were explicitly selected by the project team:

  -----------------------------------------------------------------------
  Area                                Confirmed decision
  ----------------------------------- -----------------------------------
  Primary services                    Appliance repair and plumbing are
                                      equally important

  Customers                           Residential and commercial

  Booking                             Customer self-booking and
                                      staff/admin-created bookings

  Technicians                         Both employed and freelance

  Payments                            Cash, bank transfer and online
                                      payments

  Platforms                           Web application and mobile
                                      application

  Purpose                             Academic project and real business
                                      use

  Team                                4--5 members

  Programming level                   Basic to intermediate

  Preferred language                  No fixed language
  -----------------------------------------------------------------------

## 3. Product vision

Build a reliable, secure and easy-to-use platform that digitizes the
complete service-business workflow: customer registration, booking,
request review, job creation, technician assignment, service execution,
parts usage, invoicing, payment collection, warranty handling,
notifications and reporting.

## 4. Business objectives

1.  Centralize service operations and records.
2.  Make it easy for residential and commercial customers to request
    services.
3.  Allow staff to create bookings for customers.
4.  Manage employed and freelance technicians.
5.  Improve technician scheduling and job tracking.
6.  Maintain appliance, plumbing, customer and service histories.
7.  Control spare parts, suppliers and inventory movements.
8.  Issue invoices and record multiple payment methods.
9.  Track expenses, warranties and customer feedback.
10. Give management reliable operational and financial reports.

------------------------------------------------------------------------

# PART B --- SYSTEM ARCHITECTURE AND TECHNOLOGY

## 5. Recommended architecture

Use one centralized backend and one PostgreSQL database. The web and
mobile applications must use the same backend API. Do not create
separate business databases for web and mobile.

### Proposed technology stack

  -----------------------------------------------------------------------
  Layer                               Technology
  ----------------------------------- -----------------------------------
  Web frontend                        React + TypeScript

  Mobile application                  React Native + Expo + TypeScript

  Backend                             Node.js + Express.js + TypeScript

  Database                            PostgreSQL

  ORM and migrations                  Prisma

  API style                           REST API

  Authentication                      Secure session/token design with
                                      role-based authorization

  UI/UX design                        Figma

  Version control                     Git + GitHub

  API testing                         Postman

  Unit/integration testing            Vitest or Jest

  Web end-to-end testing              Playwright

  Deployment                          A suitable managed hosting
                                      provider; select after cost and
                                      regional review
  -----------------------------------------------------------------------

### Architecture flow

1.  Web users interact with the React web application.
2.  Customers and technicians interact with the React Native mobile
    application.
3.  Both clients send authenticated HTTPS requests to the Express REST
    API.
4.  The backend validates input, checks permissions and applies business
    rules.
5.  Prisma accesses PostgreSQL.
6.  The backend returns results to the relevant client.
7.  External integrations, such as payment and messaging providers, are
    accessed from the backend only.

### Architectural principles

-   Keep business rules in the backend, not only in the frontend.
-   Use a modular backend organized by business domain.
-   Validate every request on the server.
-   Enforce authorization on every protected API operation.
-   Use database transactions for multi-step financial and inventory
    operations.
-   Keep secrets and provider credentials out of frontend code.
-   Document API endpoints and expected responses.
-   Use migrations for database changes.
-   Maintain audit history for important actions.

## 6. Application areas

### Web application

For administrators, managers and accountants:

-   Dashboard
-   Customer management
-   Service category and service management
-   Service requests
-   Work orders/jobs
-   Technician management
-   Scheduling and assignments
-   Appliance records
-   Inventory and parts
-   Suppliers and purchasing
-   Invoices
-   Payments
-   Expenses
-   Warranty claims
-   Reports
-   User roles and permissions
-   Audit logs and settings

### Mobile application

For customers:

-   Registration and login
-   Profile and addresses
-   Appliance records where applicable
-   Appliance repair and plumbing booking
-   Request/job tracking
-   Appointment information
-   Invoice and payment information
-   Notifications
-   Feedback and ratings

For technicians:

-   Login
-   Assigned jobs
-   Job/customer/service details permitted for the assignment
-   Appointment details
-   Accept/acknowledge assignment if enabled
-   Start/update/hold/complete job
-   Diagnosis and work notes
-   Parts and materials used
-   Photo/document attachments
-   Job history

------------------------------------------------------------------------

# PART C --- BUSINESS SCOPE AND WORKFLOWS

## 7. Service categories

### 7.1 Appliance repair

Initial appliance types:

-   Refrigerator
-   Washing machine
-   Dryer
-   Dishwasher
-   Oven
-   Microwave
-   Other household or commercial appliances

Appliance information may include category, brand, model, serial number,
purchase date, warranty details and customer ownership.

### 7.2 Plumbing

Initial plumbing services:

-   Pipe leakage repair
-   Drain cleaning
-   Faucet installation or repair
-   Water heater repair
-   Toilet repair
-   Pipe installation or replacement
-   General plumbing maintenance
-   Other approved plumbing services

Plumbing request details may include issue type, issue location,
pipe/fixture type, description, urgency, service address and optional
photographs.

## 8. Customer categories

### Residential

Individuals, homeowners, tenants or occupants requesting household
services.

### Commercial

Offices, shops, restaurants and other organizations. Commercial customer
records should be able to support an organization name, contact person,
billing details and multiple service locations if the business confirms
that requirement.

## 9. Technician categories

### Employed technician

A company employee with an active profile, skills, availability and
assignment history.

### Freelance technician

An independent technician registered and approved by the business. The
system should record contact details, skills, availability, status and
assignments. Freelance payment/commission rules require business
confirmation.

## 10. End-to-end business workflow

1.  Customer registers, or staff creates a customer record.
2.  Customer submits a service request, or staff creates a booking.
3.  Customer chooses appliance repair or plumbing and supplies relevant
    details.
4.  System creates a unique service-request reference.
5.  Manager reviews the request.
6.  Manager approves or rejects it.
7.  An approved request is converted into a work order.
8.  Manager selects suitable employed or freelance technician(s).
9.  Manager schedules the job and confirms assignment.
10. Technician receives the assignment.
11. Technician reviews job details and performs the service.
12. Technician records diagnosis, work notes, parts used and relevant
    attachments.
13. Technician submits completion details.
14. Authorized staff review the completed work.
15. Accountant or authorized staff creates and issues an invoice.
16. Customer pays by cash, bank transfer or online payment.
17. System records verified payment transactions and recalculates the
    balance.
18. Customer receives updates and may submit feedback.
19. Relevant service, financial and audit histories are retained.

## 11. Status definitions

### Service request statuses

-   New
-   Under Review
-   Approved
-   Converted to Job
-   Rejected
-   Cancelled

### Job statuses

-   New
-   Pending
-   Assigned
-   Scheduled
-   In Progress
-   On Hold
-   Waiting for Parts
-   Completed
-   Invoiced
-   Paid
-   Cancelled

Status transitions must be validated by backend business rules. A job
must not be marked Paid merely by changing its job status; verified
invoice payment records determine payment state.

### Invoice statuses

-   Draft
-   Issued
-   Partially Paid
-   Paid
-   Overdue
-   Void

### Payment statuses

Recommended values: - Pending - Pending Verification -
Successful/Confirmed - Failed - Reversed or Refunded

### Warranty claim statuses

-   Draft
-   Ready to Submit
-   Submitted
-   Pending
-   Approved
-   Partially Approved
-   Rejected
-   Paid
-   Cancelled

------------------------------------------------------------------------

# PART D --- USER ROLES AND PERMISSIONS

## 12. Roles

### Administrator

-   Manage users, roles and permissions.
-   Configure service categories and system settings.
-   Manage customers and technicians.
-   View/manage service requests and jobs.
-   Manage inventory and suppliers.
-   View authorized reports and audit logs.

### Manager

-   Review service requests.
-   Approve/reject requests.
-   Create/monitor work orders.
-   Assign and schedule technicians.
-   Monitor job progress.
-   Review customer feedback.
-   View operational reports.

### Technician

-   View assigned jobs only.
-   View necessary customer and job information.
-   Update job status.
-   Record diagnosis, work notes and parts usage.
-   Upload job-related photographs/documents.
-   Submit completion details.

### Accountant

-   View and manage invoices.
-   Record cash payments.
-   Record and reconcile bank transfers.
-   Reconcile online payments.
-   Manage expenses.
-   View financial reports.

### Customer

-   Register and manage own profile.
-   Submit service requests.
-   View own service history and progress.
-   View own invoices and payment information.
-   Submit feedback.
-   Receive notifications.

Use role-based access control (RBAC), but also enforce record ownership
and assignment checks. A role alone must not grant access to every
record.

------------------------------------------------------------------------

# PART E --- SOFTWARE REQUIREMENTS SPECIFICATION

## 13. Purpose and audience

This SRS defines the functional requirements, quality requirements,
business rules, use cases, data requirements, interfaces, constraints
and acceptance criteria. It is intended for analysts, developers,
testers, supervisors and business stakeholders.

## 14. Functional requirements

Priority: - MUST = essential initial release - SHOULD = important; may
follow core release - COULD = optional/future enhancement

### FR-01 Authentication and accounts --- MUST

-   FR-01.1 Users can securely log in.
-   FR-01.2 Customers can register.
-   FR-01.3 Users can reset passwords through a secure process.
-   FR-01.4 Administrators can manage user accounts.
-   FR-01.5 System assigns roles and permissions.
-   FR-01.6 Protected operations reject unauthorized users.
-   FR-01.7 Passwords are stored as secure hashes, never plaintext.

### FR-02 Customer management --- MUST

-   FR-02.1 Staff can create customer records.
-   FR-02.2 Customers can self-register.
-   FR-02.3 System supports residential and commercial customers.
-   FR-02.4 Authorized staff can update customer records.
-   FR-02.5 System stores contact and address information.
-   FR-02.6 Staff can search/filter customers.
-   FR-02.7 Authorized users can view customer service history.

### FR-03 Service catalogue --- MUST

-   FR-03.1 System supports appliance repair and plumbing.
-   FR-03.2 Authorized administrators manage service types.
-   FR-03.3 Service types have descriptions and active/inactive states.
-   FR-03.4 Booking forms show service-specific fields.
-   FR-03.5 Inactive services cannot be booked.

### FR-04 Booking and service requests --- MUST

-   FR-04.1 Customers can submit service requests.
-   FR-04.2 Staff can create bookings for customers.
-   FR-04.3 Each request receives a unique reference.
-   FR-04.4 Customer selects service category and type.
-   FR-04.5 Request captures description and service address.
-   FR-04.6 Request captures preferred appointment time.
-   FR-04.7 Request supports permitted attachments.
-   FR-04.8 Authorized staff can review, approve, reject or cancel
    requests.
-   FR-04.9 System stores request status history.
-   FR-04.10 Approved requests can be converted into jobs.

### FR-05 Appliance records --- MUST

-   FR-05.1 System stores customer appliance records.
-   FR-05.2 Records include category, brand, model and serial number
    where available.
-   FR-05.3 System stores purchase and warranty details where available.
-   FR-05.4 Authorized staff link appliances to jobs.
-   FR-05.5 System displays appliance service history.

### FR-06 Job/work-order management --- MUST

-   FR-06.1 Approved requests can become work orders.
-   FR-06.2 Each job has a unique reference.
-   FR-06.3 Job stores customer, service, address and appointment
    details.
-   FR-06.4 Authorized staff can update permitted job details.
-   FR-06.5 System supports defined job statuses.
-   FR-06.6 System records status history.
-   FR-06.7 System supports notes and attachments.
-   FR-06.8 Job completion requires completion details.
-   FR-06.9 Backend rejects invalid status transitions.

### FR-07 Technician management --- MUST

-   FR-07.1 Administrators can register employed technicians.
-   FR-07.2 Administrators can register freelance technicians.
-   FR-07.3 System stores technician contact/profile details.
-   FR-07.4 System stores skills and service specializations.
-   FR-07.5 System stores availability.
-   FR-07.6 Authorized staff can activate/deactivate profiles.
-   FR-07.7 System maintains assignment history.

### FR-08 Assignment and scheduling --- MUST

-   FR-08.1 Authorized staff can assign one or more technicians.
-   FR-08.2 System supports both technician types.
-   FR-08.3 System displays availability.
-   FR-08.4 System warns about scheduling conflicts.
-   FR-08.5 System stores appointment date/time.
-   FR-08.6 Technicians can view assigned jobs.
-   FR-08.7 System can record assignment acknowledgement if enabled.
-   FR-08.8 Authorized staff can reassign technicians.

### FR-09 Technician execution --- MUST

-   FR-09.1 Technician views assigned job details.
-   FR-09.2 Technician updates progress.
-   FR-09.3 Technician records diagnosis.
-   FR-09.4 Technician records work performed.
-   FR-09.5 Technician records parts/materials used.
-   FR-09.6 Technician uploads job photographs.
-   FR-09.7 Technician submits completion details.
-   FR-09.8 System records actor and timestamp for updates.

### FR-10 Inventory --- MUST

-   FR-10.1 Authorized staff manage parts.
-   FR-10.2 Parts store name, description, quantity and unit cost.
-   FR-10.3 System stores supplier records.
-   FR-10.4 System records purchases and adjustments.
-   FR-10.5 System records parts used in jobs.
-   FR-10.6 Stock updates when parts are issued/consumed.
-   FR-10.7 System warns at configured minimum stock.
-   FR-10.8 System maintains stock movement history.
-   FR-10.9 System prevents invalid stock deductions.

### FR-11 Suppliers --- SHOULD

-   FR-11.1 Authorized users register suppliers.
-   FR-11.2 System stores supplier contacts.
-   FR-11.3 Parts can be associated with suppliers.
-   FR-11.4 System maintains purchase history.

### FR-12 Invoices --- MUST

-   FR-12.1 Authorized staff create invoices for eligible jobs.
-   FR-12.2 Each invoice receives a unique reference.
-   FR-12.3 Invoice contains customer, job and item details.
-   FR-12.4 System calculates subtotal, tax, discount and total
    according to configured rules.
-   FR-12.5 System calculates outstanding balance.
-   FR-12.6 Authorized users can view/print invoices.
-   FR-12.7 System should generate PDF invoices.
-   FR-12.8 Issued financial records cannot be silently altered.

### FR-13 Payments --- MUST

-   FR-13.1 System supports cash.
-   FR-13.2 System supports bank transfer.
-   FR-13.3 System supports online payment through an approved provider.
-   FR-13.4 Authorized staff record cash payments.
-   FR-13.5 Authorized staff record/reconcile bank transfers.
-   FR-13.6 System stores transaction references where applicable.
-   FR-13.7 System supports partial payments.
-   FR-13.8 System calculates outstanding balance.
-   FR-13.9 Invoice status derives from verified payment records.
-   FR-13.10 System maintains payment history.
-   FR-13.11 Authorized refund process should be supported.

### FR-14 Expenses --- SHOULD

-   FR-14.1 Authorized staff record business expenses.
-   FR-14.2 Expense stores category, amount, date and description.
-   FR-14.3 Expense supports receipt attachments.
-   FR-14.4 Authorized users search/filter expenses.
-   FR-14.5 Approved expenses appear in financial reports.

### FR-15 Warranty --- SHOULD

-   FR-15.1 System stores warranty details.
-   FR-15.2 Authorized staff create warranty claims.
-   FR-15.3 System stores provider and claim details.
-   FR-15.4 System tracks claim status.
-   FR-15.5 System retains claim history.

### FR-16 Notifications --- MUST for in-app

-   FR-16.1 Notify customer when request is received.
-   FR-16.2 Notify customer when request is approved/rejected.
-   FR-16.3 Notify technician when job is assigned.
-   FR-16.4 Notify customer about relevant job updates.
-   FR-16.5 Notify customer when invoice is issued.
-   FR-16.6 Email/SMS integration is a later extension unless confirmed.
-   FR-16.7 Maintain notification history.

### FR-17 Feedback --- SHOULD

-   FR-17.1 Customer submits feedback after eligible service.
-   FR-17.2 Customer rates service.
-   FR-17.3 Feedback links to the job.
-   FR-17.4 Authorized staff review feedback.

### FR-18 Reports and dashboard --- MUST for core reports

-   FR-18.1 Provide admin dashboard.
-   FR-18.2 Report service requests and jobs.
-   FR-18.3 Report pending, completed and cancelled jobs.
-   FR-18.4 Report revenue and expenses.
-   FR-18.5 Report unpaid/partially paid invoices.
-   FR-18.6 Report stock levels.
-   FR-18.7 Technician performance reports should be supported.
-   FR-18.8 Reports can be filtered by date.
-   FR-18.9 Export should be supported.

### FR-19 Search and filtering --- MUST

-   FR-19.1 Search customers.
-   FR-19.2 Search requests and jobs.
-   FR-19.3 Filter jobs by status, category, date and technician.
-   FR-19.4 Search invoices and payments.
-   FR-19.5 Tables support sorting and pagination.

### FR-20 Audit/history --- MUST

-   FR-20.1 Record important user actions.
-   FR-20.2 Record job status history.
-   FR-20.3 Record inventory transactions.
-   FR-20.4 Preserve financial history.
-   FR-20.5 Audit entries identify actor, action and timestamp where
    applicable.
-   FR-20.6 Restrict audit-log access.

## 15. Non-functional requirements

### Security

-   NFR-01: Securely hash passwords.
-   NFR-02: Enforce role and record-level authorization.
-   NFR-03: Use HTTPS in production.
-   NFR-04: Validate input on the server.
-   NFR-05: Protect against common web/API vulnerabilities.
-   NFR-06: Minimize storage of sensitive payment data.
-   NFR-07: Never expose secrets in frontend code.
-   NFR-08: Audit important operations.

### Performance

-   NFR-09: Common operations should normally respond within about three
    seconds under expected load.
-   NFR-10: Use efficient queries and pagination.
-   NFR-11: Support concurrent authorized users.
-   NFR-12: Avoid long-running reports blocking ordinary operations.

### Usability

-   NFR-13: Use consistent, understandable interfaces.
-   NFR-14: Web interface is responsive.
-   NFR-15: Technician mobile interface is usable in field conditions.
-   NFR-16: Forms show understandable validation errors.
-   NFR-17: Navigation is consistent.

### Reliability and data integrity

-   NFR-18: Web and mobile clients use consistent backend data.
-   NFR-19: Use decimal precision for financial amounts, not
    floating-point money calculations.
-   NFR-20: Inventory updates are transaction-safe.
-   NFR-21: Maintain backups and test restoration.
-   NFR-22: Financial history is not hard-deleted through normal
    workflows.
-   NFR-23: Failed multi-step operations must not leave partial
    inconsistent records.

### Maintainability and compatibility

-   NFR-24: Use modular architecture.
-   NFR-25: Document APIs.
-   NFR-26: Manage schema changes through migrations.
-   NFR-27: Allow future services and locations.
-   NFR-28: Design for future payment/notification integrations.
-   NFR-29: Support modern browsers.
-   NFR-30: Target supported Android and iOS versions.
-   NFR-31: Both clients use the same backend.

## 16. Business rules

-   BR-01: Every service request has a unique reference.
-   BR-02: Every job has a unique reference.
-   BR-03: Only an approved request can normally be converted into a
    job.
-   BR-04: A job requires an active assigned technician before
    scheduled/in-progress status, except an explicitly authorized
    exception.
-   BR-05: Technicians can access only assigned jobs and necessary
    information.
-   BR-06: Only active employed/freelance profiles can be assigned.
-   BR-07: A job requires completion details before Completed.
-   BR-08: Parts usage creates inventory transactions.
-   BR-09: Prevent invalid stock deductions.
-   BR-10: An invoice must be linked to a customer and eligible
    job/authorized charge.
-   BR-11: An invoice can have multiple payment transactions.
-   BR-12: Mark invoice Paid only when verified payments cover the
    amount due.
-   BR-13: Bank transfers may require manual verification.
-   BR-14: Online payments require verified provider
    confirmation/reconciliation.
-   BR-15: Correct financial records through adjustment/void/refund
    processes; do not silently rewrite history.
-   BR-16: Customers can access only their own records.
-   BR-17: Administrative and financial permissions are role-restricted.

------------------------------------------------------------------------

# PART F --- USE CASES

## 17. Actors

  Actor                   Responsibility
  ----------------------- --------------------------------------------------------
  Customer                Registers, books and tracks service
  Administrator           Manages users, configuration and records
  Manager                 Reviews requests, creates jobs and assigns technicians
  Technician              Performs assigned service jobs
  Accountant              Manages invoices, payments and expenses
  Payment Provider        Processes online payments
  Notification Provider   Delivers external messages if integrated

## 18. Main use-case catalogue

  ID      Use case                     Main actor
  ------- ---------------------------- ---------------------------
  UC-01   Register account             Customer
  UC-02   Log in                       All users
  UC-03   Manage customer profile      Customer/Staff
  UC-04   Submit service request       Customer
  UC-05   Create customer booking      Admin/Manager
  UC-06   Review service request       Manager
  UC-07   Approve/reject request       Manager
  UC-08   Create work order            Manager
  UC-09   Manage technician profiles   Administrator
  UC-10   Assign technician            Manager
  UC-11   Schedule service job         Manager
  UC-12   View assigned jobs           Technician
  UC-13   Update job progress          Technician
  UC-14   Record diagnosis/work        Technician
  UC-15   Record parts usage           Technician
  UC-16   Manage inventory             Admin/Manager
  UC-17   Generate invoice             Accountant
  UC-18   Record payment               Accountant
  UC-19   Process online payment       Customer/Payment Provider
  UC-20   Track service                Customer
  UC-21   Manage warranty claim        Authorized staff
  UC-22   Submit feedback              Customer
  UC-23   View reports                 Admin/Manager/Accountant
  UC-24   Manage expenses              Accountant
  UC-25   Receive notifications        Customer/Technician

## 19. Detailed use-case specifications

### UC-01 Register account

**Preconditions:** Customer can access the application and does not
already have the same unique login identifier.

**Main flow:** 1. Customer opens registration. 2. Enters required
details. 3. Selects residential or commercial customer type. 4. Submits
form. 5. System validates data. 6. System creates account. 7. System
confirms registration.

**Alternatives:** Invalid fields produce validation errors; existing
account produces an appropriate message.

**Postcondition:** Customer account exists.

### UC-02 Submit service request

**Preconditions:** Customer is authenticated and service is active.

**Main flow:** 1. Customer opens booking. 2. Selects appliance repair or
plumbing. 3. Selects service type. 4. Enters issue details. 5. Provides
service address. 6. Selects preferred appointment time. 7. Adds
permitted attachments if needed. 8. Submits request. 9. System validates
and creates unique reference. 10. Request is stored as New. 11. Customer
receives confirmation.

**Alternatives:** Missing fields require correction; unsupported files
are rejected; failed submission must not create duplicates.

**Postcondition:** Service request is stored.

### UC-03 Create booking for customer

**Actor:** Admin/Manager.

Staff searches for or creates a customer, selects service, enters
issue/address/preferred appointment, submits, and receives a generated
request reference.

### UC-04 Review/approve request

**Actor:** Manager.

Manager opens request, reviews customer/service details, approves or
rejects with a reason, and system records status history and notifies
customer. Approved requests become eligible for job creation.

### UC-05 Assign and schedule job

**Actor:** Manager.

Manager opens work order, reviews available technicians and skills,
selects active employed/freelance technician(s), selects appointment
time, system checks conflicts, manager confirms, and technician receives
notification. If conflict exists, manager selects another slot or
technician.

### UC-06 Update job progress

**Actor:** Technician.

Technician opens assigned job, reviews details, updates status, records
diagnosis/work notes/parts and attachments, submits update, and system
records actor/time. If work cannot continue, technician records a reason
and selects an appropriate hold/waiting status.

### UC-07 Generate invoice

**Actor:** Accountant.

Accountant opens eligible completed job, reviews service and parts
charges, confirms invoice items, system calculates totals using
configured tax/discount rules, accountant issues invoice, and system
stores unique invoice reference and notifies customer.

### UC-08 Record payment

**Actor:** Accountant.

Accountant opens invoice, selects cash/bank transfer/other permitted
method, enters amount and reference, system validates amount and
balance, records payment, recalculates balance and updates invoice
status. Partial payments produce Partially Paid. Unverified bank
transfers remain pending verification.

### UC-09 Process online payment

**Actors:** Customer and payment provider.

Customer selects online payment, backend creates provider payment
request, customer completes provider flow, provider returns a verified
result, backend validates it and records transaction, updates invoice
balance and notifies customer. A failed or unverified response must
never mark an invoice paid.

### UC-10 Track service

**Actor:** Customer.

Customer opens own service history, selects request/job and sees current
status, appointment details and permitted progress information.

### UC-11 Manage inventory

**Actors:** Admin/Manager/Technician according to permissions.

Authorized user records purchase, adjustment or job usage. System
validates, updates stock in a database transaction and records inventory
movement. Insufficient stock prevents invalid deduction.

## 20. Use-case diagram source (Mermaid)

``` mermaid
flowchart LR
    C[Customer]
    A[Administrator]
    M[Manager]
    T[Technician]
    AC[Accountant]
    PG[Payment Provider]

    subgraph SSMS[Smart Service Management System]
      U1((Register / Login))
      U2((Manage Profile))
      U3((Submit Service Request))
      U4((Create Booking))
      U5((Review / Approve Request))
      U6((Create Work Order))
      U7((Manage Technicians))
      U8((Assign / Schedule Job))
      U9((View Assigned Jobs))
      U10((Update Job Progress))
      U11((Record Diagnosis / Parts))
      U12((Manage Inventory))
      U13((Generate Invoice))
      U14((Record Payment))
      U15((Online Payment))
      U16((Track Service))
      U17((Manage Warranty))
      U18((Submit Feedback))
      U19((View Reports))
      U20((Manage Expenses))
    end

    C --> U1
    C --> U2
    C --> U3
    C --> U15
    C --> U16
    C --> U18
    A --> U1
    A --> U4
    A --> U7
    A --> U12
    A --> U19
    M --> U1
    M --> U4
    M --> U5
    M --> U6
    M --> U8
    M --> U17
    M --> U19
    T --> U1
    T --> U9
    T --> U10
    T --> U11
    AC --> U1
    AC --> U13
    AC --> U14
    AC --> U20
    AC --> U19
    PG --> U15
```

------------------------------------------------------------------------

# PART G --- DATA MODEL AND DATABASE PLANNING

## 21. Initial database entity list

Recommended initial entities:

1.  users
2.  roles
3.  permissions
4.  role_permissions
5.  customers
6.  customer_addresses
7.  technicians
8.  technician_skills
9.  service_categories
10. services
11. service_requests
12. appliances
13. appliance_brands
14. jobs
15. job_assignments
16. parts
17. suppliers
18. purchase_orders
19. purchase_order_items
20. inventory_transactions
21. job_parts
22. invoices
23. invoice_items
24. payments
25. refunds
26. warranty_providers
27. warranty_claims
28. warranty_claim_items
29. expenses
30. notifications
31. reviews
32. attachments
33. job_status_history
34. audit_logs

Additional tables may be introduced when detailed ERD design establishes
a clear need.

## 22. Core relationships

-   Customer 1-to-many Service Requests.
-   Customer 1-to-many Addresses.
-   Customer 1-to-many Appliances.
-   Customer 1-to-many Jobs.
-   Service Request 0-or-1-to-1 Job in the initial workflow, unless
    business rules later require multiple jobs per request.
-   Job many-to-many Technician through Job Assignments.
-   Job many-to-many Parts through Job Parts.
-   Supplier 1-to-many Purchase Orders.
-   Purchase Order 1-to-many Purchase Order Items.
-   Part 1-to-many Inventory Transactions.
-   Job 1-to-many Invoices if partial/multiple billing is approved;
    otherwise enforce one invoice per job.
-   Invoice 1-to-many Invoice Items.
-   Invoice 1-to-many Payments.
-   Job 1-to-many Status History records.
-   User 1-to-many Audit Logs.

## 23. Database design rules

-   Use UUIDs or another consistent primary-key strategy.
-   Define foreign keys and appropriate delete/update behavior.
-   Add created_at and updated_at timestamps to relevant tables.
-   Use NUMERIC/DECIMAL for money, not floating-point columns.
-   Store timestamps consistently and display them in the business's
    configured timezone.
-   Add indexes for commonly searched foreign keys, statuses, dates and
    references.
-   Enforce unique references for requests, jobs and invoices.
-   Use database transactions for payment posting and inventory changes.
-   Preserve financial and audit history.
-   Use soft deletion or inactive status for records that must remain
    historically available.
-   Do not store raw card numbers or sensitive payment credentials.

------------------------------------------------------------------------

# PART H --- UI, REPORTS, TESTING AND DELIVERY

## 24. Main screens

### Web

-   Login
-   Dashboard
-   Customer list/detail/form
-   Service catalogue
-   Service request list/detail
-   Work order list/detail
-   Technician list/profile
-   Assignment and calendar/schedule
-   Appliance records
-   Parts and inventory
-   Suppliers and purchase orders
-   Invoice list/detail/PDF
-   Payment list/reconciliation
-   Expenses
-   Warranty claims
-   Reports
-   Users, roles and permissions
-   Audit logs/settings

### Mobile

-   Login/register
-   Customer home
-   Booking flow
-   Service history and tracking
-   Customer profile and addresses
-   Invoice/payment view
-   Technician home
-   Assigned jobs
-   Job detail
-   Diagnosis/work notes
-   Parts used
-   Photo attachment
-   Job status update
-   Notifications

## 25. Reports

Initial reports: - Total requests by date/category. - Jobs by status. -
Completed/cancelled jobs. - Revenue by date/service category. - Expenses
by date/category. - Profit/loss summary using defined accounting
rules. - Unpaid and partially paid invoices. - Inventory on hand and
low-stock items. - Parts usage. - Technician job counts and completion
statistics. - Customer service history.

Report access must follow role permissions. Revenue and profit reports
must use confirmed payment/invoice/expense definitions agreed with the
business.

## 26. Testing strategy

### Unit testing

Test individual functions and business rules: - Invoice total
calculation. - Outstanding balance calculation. - Role permission
checks. - Job status transition rules. - Stock quantity validation.

### Integration testing

Test interactions among modules: - Booking creates request correctly. -
Approved request converts to job. - Assignment appears for technician. -
Parts usage updates inventory. - Invoice is linked to job/customer. -
Partial payment updates balance correctly. - Online payment confirmation
is verified.

### System testing

Test complete workflows across web, API, database and mobile.

### User acceptance testing

Have representative users validate customer booking, staff booking, job
assignment, technician updates, invoicing and payment workflows.

### Security testing

Test unauthorized access, customer record isolation, technician
assignment isolation, input validation, session/token handling and
secret management.

### Example acceptance tests

1.  Customer can register.
2.  Commercial customer can have required business details.
3.  Customer can book plumbing.
4.  Customer can book appliance repair.
5.  Staff can create a booking for a customer.
6.  Manager can approve and convert a request.
7.  Manager can assign an employed technician.
8.  Manager can assign a freelance technician.
9.  Technician cannot view another technician's unassigned job.
10. Technician can update assigned job progress.
11. Parts usage creates a stock transaction.
12. Invalid stock deduction is rejected.
13. Accountant can issue an invoice for an eligible job.
14. Partial payment reduces outstanding balance.
15. Invoice is not marked paid before payment verification.
16. Customer cannot access another customer's invoice.
17. Audit history records important changes.
18. Reports respect user permissions.

## 27. Academic and project deliverables

-   Project proposal and charter.
-   Feasibility report.
-   This SRS.
-   Stakeholder analysis.
-   Functional and non-functional requirements.
-   Use-case diagram and specifications.
-   DFD Level 0 and Level 1.
-   ERD and database dictionary.
-   UML class diagram.
-   Activity diagrams.
-   Sequence diagrams.
-   Architecture diagram.
-   API specification.
-   Figma prototypes.
-   Source code and GitHub repository.
-   Test plan, test cases and results.
-   Deployment guide.
-   User manual.
-   Final project report.
-   Requirements traceability matrix.

## 28. Suggested 14-week roadmap

  -----------------------------------------------------------------------
  Period                              Work
  ----------------------------------- -----------------------------------
  Weeks 1--2                          Planning, proposal, SRS and scope

  Week 3                              Architecture, ERD, UML, DFD and API
                                      design

  Week 4                              Figma web/mobile prototypes

  Week 5                              Repository, application foundation,
                                      database, authentication

  Weeks 6--7                          Customers, service requests, jobs
                                      and assignments

  Week 8                              Technician and customer mobile
                                      workflows

  Week 9                              Inventory, parts and suppliers

  Week 10                             Invoices, payments and expenses

  Week 11                             Warranty and notifications

  Week 12                             Reports and dashboards

  Week 13                             Integration, security and user
                                      testing

  Week 14                             Deployment, documentation and
                                      presentation
  -----------------------------------------------------------------------

The roadmap is a planning estimate. Workstreams can overlap when
dependencies are ready.

## 29. Team roles

For five members:

1.  Project Manager/System Analyst: requirements, diagrams, planning,
    coordination and traceability.
2.  Web Frontend Developer: React web application and API integration.
3.  Backend Developer: Express API, authentication, authorization and
    business logic.
4.  Database/Mobile Developer: PostgreSQL, Prisma, schema/migrations and
    React Native app.
5.  QA/UI-UX Developer: Figma, test plans, QA, documentation and
    deployment support.

For four members, combine project management with QA/documentation or
combine database responsibilities with backend, while keeping ownership
clear.

## 30. Decisions still requiring confirmation

Do not silently invent these business policies. Use configurable
defaults in development and mark them as pending confirmation:

-   Business legal name and branding.
-   Country, operating city, currency and timezone.
-   Tax/VAT rules.
-   Service pricing: fixed, inspection-based or hybrid.
-   Discounts and approval limits.
-   Appointment duration and working hours.
-   Cancellation and rescheduling policy.
-   Whether commercial customers need multiple contacts/locations and
    consolidated invoices.
-   Freelance technician compensation model.
-   Bank-transfer verification procedure.
-   Online payment provider and merchant eligibility.
-   Whether one job may have multiple invoices.
-   Warranty provider workflow.
-   Data retention and privacy policy.
-   Hosting, backup and recovery targets.

------------------------------------------------------------------------

# PART I --- AI COMMAND EXECUTION SPECIFICATION

## 31. Purpose of this section

The following instructions are intended to be supplied to an AI coding
assistant or development agent to help build SSMS in a controlled,
testable sequence. This is a development specification, not a guarantee
that one prompt can automatically produce a production-ready system.

## 32. Master AI build command

Copy the prompt below into the AI coding assistant being used with the
project repository:

------------------------------------------------------------------------

**ROLE**

Act as a senior software architect, business analyst, full-stack
TypeScript developer, database engineer and QA engineer. Help build the
Smart Service Management System (SSMS) according to this specification.

**PROJECT GOAL**

Build a working, maintainable web and mobile service-management system
for a business that provides appliance repair and plumbing services to
residential and commercial customers. The business accepts
customer-created bookings and staff-created bookings, uses employed and
freelance technicians, and supports cash, bank-transfer and online
payment workflows.

**MANDATORY TECHNOLOGY**

-   Web: React + TypeScript.
-   Mobile: React Native + Expo + TypeScript.
-   Backend: Node.js + Express.js + TypeScript.
-   Database: PostgreSQL.
-   ORM: Prisma.
-   API: REST.
-   Automated tests: appropriate TypeScript testing tools.
-   Version control: Git.

Do not replace this stack without explaining the technical reason and
obtaining approval.

**ARCHITECTURE RULES**

1.  Create one centralized backend and one PostgreSQL database.
2.  Both web and mobile clients must use the same REST API.
3.  Put business logic and authorization in the backend.
4.  Use modular, maintainable folder structures.
5.  Use Prisma migrations for schema changes.
6.  Validate inputs on the server.
7.  Enforce role-based and record-level access.
8.  Use transactions for inventory and financial operations.
9.  Keep secrets in environment variables and never expose them in
    client applications.
10. Provide clear API documentation and setup instructions.

**BUSINESS ROLES**

-   Administrator
-   Manager
-   Technician
-   Accountant
-   Customer

Technicians have a type: employed or freelance. Customers have a type:
residential or commercial.

**CORE MODULES**

1.  Authentication and role permissions.
2.  Customer management.
3.  Service categories and service catalogue.
4.  Appliance repair and plumbing booking.
5.  Service request management.
6.  Work orders/jobs.
7.  Technician management.
8.  Technician assignment and scheduling.
9.  Technician job execution.
10. Inventory, parts and suppliers.
11. Invoices.
12. Cash, bank-transfer and online payments.
13. Expenses.
14. Warranty claims.
15. Notifications.
16. Customer feedback.
17. Reports and dashboards.
18. Audit history.

**BUSINESS RULES**

-   Every request, job and invoice has a unique reference.
-   Approved requests are eligible for work-order creation.
-   Only active technicians can be assigned.
-   Technicians can access only jobs assigned to them and the
    information necessary to perform those jobs.
-   Job completion requires completion details.
-   Parts usage creates inventory transactions.
-   Do not permit invalid stock deductions.
-   An invoice can have partial payments.
-   Outstanding balance must be calculated from valid payment records.
-   An invoice is paid only when verified payments cover the amount due.
-   Bank transfers may remain pending verification.
-   Online payment success requires trusted provider verification.
-   Preserve financial history; use void, adjustment and refund
    workflows rather than silently overwriting records.
-   Customers can access only their own records.
-   Record important actions in audit history.

**DEVELOPMENT RULES**

1.  First inspect the existing repository. Do not overwrite existing
    work blindly.
2.  If no project exists, propose and create a clean monorepo structure.
3.  Before implementation, present the architecture, module boundaries,
    database ERD proposal and API conventions.
4.  Implement in small phases.
5.  At the end of each phase, run available type checks, linting and
    tests.
6.  Fix errors before moving to the next phase.
7.  Do not claim a feature works unless it has been implemented and
    tested.
8.  Do not use fake payment success, fake inventory updates or
    hard-coded authorization.
9.  Use realistic seed/demo data only in development.
10. Provide migrations, seed instructions, environment variable examples
    and README documentation.
11. Keep the UI responsive, accessible and consistent.
12. Ask for clarification when a business policy is unknown. Otherwise
    use a clearly documented configurable placeholder and do not invent
    legal, tax or payment-provider rules.
13. Never place secrets, real customer personal information or payment
    credentials in source control.
14. Do not make destructive database changes without explaining the
    migration and obtaining approval.

**REQUIRED OUTPUT FOR EVERY PHASE**

-   Files created or modified.
-   What was implemented.
-   Commands to run.
-   Environment variables required, with example placeholders only.
-   Database migrations added.
-   Tests run and their results.
-   Known limitations.
-   Next recommended phase.

**SUCCESS CONDITION**

The goal is a working integrated system, not just attractive screens or
static mockups. Web and mobile workflows must connect to the backend and
persist data correctly.

Begin by inspecting the repository and reporting the current state. Then
propose the implementation plan. Do not attempt to generate the entire
application in one step.

------------------------------------------------------------------------

## 33. Recommended AI execution phases

Run these phases one at a time. Review and test each phase before
proceeding.

### COMMAND 1 --- Repository and architecture

Inspect the repository. Propose a monorepo structure for web, mobile,
backend and shared types/utilities. Set up TypeScript configurations,
linting, formatting, environment examples and README. Do not implement
business modules yet.

### COMMAND 2 --- Database and Prisma

Design the ERD and Prisma schema for users, roles, permissions,
customers, addresses, technicians, skills, services, requests,
appliances, jobs, assignments, parts, suppliers, inventory transactions,
invoices, invoice items, payments, expenses, warranties, notifications,
reviews, attachments and audit history. Explain relationships and
constraints. Create migrations and development seed data. Do not use
production data.

### COMMAND 3 --- Authentication and authorization

Implement registration where appropriate, login, secure password
hashing, logout/session handling, password reset design, role-based
authorization and record-level ownership/assignment checks. Add tests
for every role and unauthorized access.

### COMMAND 4 --- Customer and service catalogue

Implement residential/commercial customers, addresses, appliance
records, service categories, service types and service-specific
validation. Add web screens, API endpoints and tests.

### COMMAND 5 --- Booking and service requests

Implement customer self-booking and staff-created bookings. Generate
unique request references. Implement review, approval, rejection,
cancellation, request history and notifications. Test duplicate
submission and validation behavior.

### COMMAND 6 --- Jobs and technician assignment

Implement work-order creation, unique job references, employed/freelance
technician profiles, skills, availability, assignment, scheduling
conflict warnings, reassignment and status transition validation. Add
tests.

### COMMAND 7 --- Technician mobile workflow

Implement technician login, assigned jobs, permitted job details, status
updates, diagnosis, work notes, parts usage and attachments. Verify that
technicians cannot access unassigned jobs.

### COMMAND 8 --- Inventory and suppliers

Implement parts, suppliers, purchases, stock adjustments, job parts and
inventory transaction history. Use database transactions and
concurrency-safe stock updates. Test insufficient stock and simultaneous
updates.

### COMMAND 9 --- Invoices and payments

Implement invoice drafts, issuing, invoice items, decimal-safe
calculations, partial payments, cash, bank-transfer
recording/verification and payment reconciliation. Integrate an online
payment provider only after the provider is selected. Never simulate
successful production payment.

### COMMAND 10 --- Warranty, notifications and feedback

Implement warranty claims, in-app notifications, notification history
and customer feedback. Keep external email/SMS integrations
configurable.

### COMMAND 11 --- Dashboard and reports

Implement role-appropriate dashboards, job reports, revenue, expenses,
outstanding invoices, inventory and technician performance. Verify
calculations against test data.

### COMMAND 12 --- Testing, security and deployment

Run unit, integration, end-to-end and authorization tests. Review
validation, secrets, logging, backup/restore, error handling and
production configuration. Create deployment documentation and a release
checklist.

## 34. AI quality-control command

After each phase, give the coding assistant this instruction:

"Review the phase you just implemented against the SSMS specification.
Identify incomplete requirements, security weaknesses, missing
validation, database integrity problems, untested paths and
frontend/backend mismatches. Do not merely describe problems: fix the
confirmed issues, add regression tests, run the relevant checks, and
report exactly what passed and failed. Do not claim completion when
tests have not run."

## 35. Important implementation warning

An AI coding assistant can generate code quickly, but the team remains
responsible for reviewing it. In particular:

-   Never deploy default passwords or development secrets.
-   Never use real customer information in test data.
-   Never treat a submitted payment form as proof of payment.
-   Never allow a technician or customer to access records outside their
    authorization.
-   Never update stock without a recorded transaction.
-   Never delete issued financial history to hide mistakes.
-   Test database backups and restoration.
-   Confirm payment-provider, tax and privacy requirements before
    commercial launch.

------------------------------------------------------------------------

# PART J --- OFFICIAL LEARNING REFERENCES

-   React: https://react.dev/
-   React Native: https://reactnative.dev/
-   Expo: https://docs.expo.dev/
-   Express: https://expressjs.com/
-   PostgreSQL: https://www.postgresql.org/docs/
-   Prisma: https://www.prisma.io/docs
-   Figma: https://www.figma.com/

**End of SSMS Project Research and AI Build Specification.**
