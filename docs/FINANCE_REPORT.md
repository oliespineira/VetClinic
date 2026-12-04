# Financial management and reporting

## Design

An estimate stores a quoted euro amount for a client and the budget in effect when the quote was issued. A manager can approve or change the limit for that client at their clinic. An estimate above the limit displays a warning. A new invoice above the current limit is rejected before stock is deducted. The audit log records each budget change.

An invoice consists of line items for completed treatments or over-the-counter products. The line stores the description, quantity, and unit price at issue time. That keeps the original invoice total intact if a vet later corrects the cost of a treatment. A treatment can appear on one invoice. An OTC sale deducts stock in the same transaction that saves the invoice.

Each payment records an amount, method, and date. The invoice adds the line totals to get the charged amount and adds the payments to get the amount collected. The outstanding balance is charged minus collected. For example, a €300 surgery and a €150 medication make a €450 invoice. A €250 payment leaves €200 outstanding. This is a worked example using two invoice lines.

The app uses `BigDecimal` for money. Invoice and payment references identify repeat requests. The database locks an invoice while a payment is recorded, so two requests cannot both spend the same outstanding balance.

A manager can record one commission per completed treatment performed by a vet in their clinic. The `PaymentRule` interface lets the service call either `PercentageRule` or `FixedFeeRule`. The percentage rule rounds the result to cents. Commission records are separate from client payments and record the management decision in the audit log.

The monthly report counts invoices by issue date and collections by payment date. It subtracts commission payouts and recorded operating expenses from collections to show net cash for the month. The dashboard adds the clinic's current outstanding balance and uses the existing inventory service for low-stock alerts.

## Tests

| Check | Expected result |
| --- | --- |
| Partial and full payments | €450 charged and €250 paid gives €200 outstanding. Paying the balance changes the invoice to paid. |
| Invalid and repeated payments | The invoice rejects overpayments, fractions of a cent, and a repeated payment reference. |
| Treatment eligibility | Planned surgery is ineligible for billing and commission. A completed surgery is billed at its final cost. |
| Price history | Changing a treatment cost after billing leaves the original invoice amount intact. |
| Budget and OTC stock | An above-budget estimate warns, an above-budget invoice is rejected, and an approved OTC sale deducts inventory once. |
| Payment strategies | Percentage and fixed fees produce their expected amounts, and invalid rules are rejected. |
| Reporting and access | The manager sees the clinic's cash totals and outstanding balance. A receptionist is denied access to the report. |

The test suite includes unit tests for the invoice and payment rules, plus Spring HTTP tests that use the real database and employee roles. `./mvnw clean verify` runs the tests and writes the JaCoCo report to `target/site/jacoco/index.html`.

The combined suite passed 63 tests, including 13 finance tests. JaCoCo measured 80.1% line coverage overall and 93.1% in the finance package. The original finance JAR also passed the invoice, commission, reporting, stock rollback, and concurrent payment scenarios in a separate macOS guest with a standalone Java 21 runtime. The cleanup build repeated those scenarios against the latest main branch on the development Mac.
