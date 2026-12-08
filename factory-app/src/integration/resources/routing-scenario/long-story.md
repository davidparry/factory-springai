REQ-1: Refund a card payment (full specification)

Summary
As a support agent I want to refund a settled card payment, in full or in part, so that the customer
gets their money back without a developer's help. A supervisor approves large refunds. Every refund is
audited, the customer is told by email, and finance can export each day's refunds.

This specification is complete for this release. Where it names a value, that value is required.

Repository: https://github.com/davidparry/petstore-factory

Definitions
- Payment: a card payment taken through the existing PaymentGateway. Each payment has a payment id (a
  UUID), an amount, a currency, a customer id, a settlement timestamp and a status.
- Refundable payment: a payment whose status is SETTLED or PARTIALLY_REFUNDED.
- Amount: an integer number of cents of the payment's currency. Every amount in this specification, in
  the API and in storage is in cents. No amount is ever a decimal or a float, and nothing is rounded.
- Supported currencies: EUR, GBP and USD. A refund is always in the payment's currency.
- Reserved amount: the sum of the amounts of the payment's refunds whose status is PENDING_APPROVAL,
  SUBMITTED or COMPLETED.
- Refundable balance: the payment's amount minus its reserved amount.
- Completed total: the sum of the amounts of the payment's refunds whose status is COMPLETED.
- Full refund: a refund whose amount equals the refundable balance when it is requested.
- Partial refund: a refund of at least 1 cent and less than the refundable balance. A payment can have
  any number of refunds while its refundable balance is above 0.
- Support agent: a signed-in employee with the role REFUND_AGENT.
- Supervisor: a signed-in employee with the role REFUND_SUPERVISOR. A supervisor may also do everything
  a support agent may do.
- Finance user: a signed-in employee with the role FINANCE_VIEWER.
- Approval threshold: 50,000 cents, which is 500.00 in the payment's currency.
- Reason code: exactly one of DUPLICATE_CHARGE, PRODUCT_NOT_RECEIVED, PRODUCT_RETURNED,
  SERVICE_CANCELLED and GOODWILL. Every refund carries one reason code.
- Note: optional free text of at most 500 characters.
- Idempotency key: a UUID the client chooses for each refund request.
- All times are UTC, written as ISO-8601 timestamps with seconds, such as 2026-10-30T14:05:09Z.

PaymentGateway
The PaymentGateway is already in production and this story does not change it. Its refund operation is
synchronous: it answers CONFIRMED, or DECLINED with a decline code. Its retries and timeouts happen
inside the gateway.

Refund statuses
A refund has exactly one of these statuses:
- PENDING_APPROVAL: its amount is at or above the approval threshold and it waits for a supervisor.
- SUBMITTED: it was sent to the PaymentGateway, which has not answered yet.
- COMPLETED: the gateway answered CONFIRMED.
- REJECTED: a supervisor rejected it, or it expired. It never reached the gateway.
- FAILED: the gateway answered DECLINED.
A status only moves along these paths: PENDING_APPROVAL to SUBMITTED or REJECTED, and SUBMITTED to
COMPLETED or FAILED. COMPLETED, REJECTED and FAILED are final.

Payment status after refunds
- When the completed total equals the payment's amount, the payment status becomes REFUNDED.
- When the completed total is above 0 and below the payment's amount, the payment status becomes
  PARTIALLY_REFUNDED.
- A REJECTED or FAILED refund never changes the payment's status.

Business rules
- BR-1: Only a refundable payment can be refunded.
- BR-2: A refund's amount is at least 1 cent and at most the refundable balance.
- BR-3: A payment whose settlement timestamp is more than 180 times 24 hours before the request
  timestamp cannot be refunded.
- BR-4: A refund of 50,000 cents or more is created as PENDING_APPROVAL and nothing is sent to the
  gateway until a supervisor approves it. A refund below 50,000 cents is created as SUBMITTED and sent
  to the gateway at once.
- BR-5: The supervisor who approves or rejects a refund must not be the employee who requested it.
- BR-6: A second request with the same idempotency key within 24 hours of the first returns the first
  request's refund and creates nothing. A request that reuses a key within 24 hours with a different
  payment id, amount or reason code is rejected with IDEMPOTENCY_KEY_REUSED.
- BR-7: At most one refund of a payment is SUBMITTED at a time.
- BR-8: A refund that has been PENDING_APPROVAL for more than 72 hours expires: it becomes REJECTED with
  the rejection reason EXPIRED. The expiry job runs at minute 0 of every hour.
- BR-9: A refund that becomes REJECTED or FAILED stops counting in the reserved amount, so its amount
  is back in the refundable balance.

Acceptance criteria
AC-1: Given a settled payment of 10,000 cents, when a support agent requests a full refund with reason
DUPLICATE_CHARGE, then a refund of 10,000 cents is created as SUBMITTED and sent to the gateway.
AC-2: Given the gateway answers CONFIRMED for that refund, then the refund becomes COMPLETED and the
payment status becomes REFUNDED.
AC-3: Given a settled payment of 10,000 cents, when a support agent requests a partial refund of 2,500
cents and the gateway answers CONFIRMED, then the payment status becomes PARTIALLY_REFUNDED and the
refundable balance is 7,500 cents.
AC-4: Given a payment with a refundable balance of 7,500 cents, when a support agent requests a refund
of 7,501 cents, then the request is rejected with REFUND_EXCEEDS_BALANCE and no refund is created.
AC-5: Given a refundable payment, when a support agent requests a refund of 0 cents, a negative amount
or an amount that is not an integer, then the request is rejected with INVALID_AMOUNT.
AC-6: Given a payment with status REFUNDED, CHARGED_BACK, AUTHORIZED or VOIDED, when a refund is
requested, then the request is rejected with PAYMENT_NOT_REFUNDABLE.
AC-7: Given a payment settled exactly 180 times 24 hours before the request, when a refund is
requested, then it is accepted; given one settled 1 second earlier than that, the request is rejected
with REFUND_WINDOW_CLOSED.
AC-8: Given a refundable payment, when a support agent requests a refund of 50,000 cents, then the
refund is created as PENDING_APPROVAL, nothing is sent to the gateway, and the refundable balance
drops by 50,000 cents.
AC-9: Given a refund that is PENDING_APPROVAL, when a supervisor who did not request it approves it,
then it becomes SUBMITTED and is sent to the gateway.
AC-10: Given a refund that is PENDING_APPROVAL, when a supervisor who did not request it rejects it
with a note, then it becomes REJECTED, nothing is sent to the gateway, and its amount is back in the
refundable balance.
AC-11: Given a refund requested by a supervisor, when the same supervisor approves or rejects it, then
the action is rejected with SELF_APPROVAL_NOT_ALLOWED and the refund stays PENDING_APPROVAL.
AC-12: Given a refund that became PENDING_APPROVAL at 2026-10-01T08:30:00Z and was not decided, when
the expiry job runs at 2026-10-04T09:00:00Z, then the refund becomes REJECTED with the rejection
reason EXPIRED.
AC-13: Given the gateway answers DECLINED with decline code CARD_CLOSED for a SUBMITTED refund, then
the refund becomes FAILED with declineCode CARD_CLOSED and the payment status does not change.
AC-14: Given a first request with an idempotency key, when a second request with the same key and the
same payment id, amount and reason code arrives 10 minutes later, then the answer holds the first
request's refund id and status, and no second refund exists.
AC-15: Given a payment with a refund that is SUBMITTED, when another refund of that payment is
requested, then the request is rejected with REFUND_IN_PROGRESS.
AC-16: Given a payment in JPY, when a refund is requested, then the request is rejected with
CURRENCY_NOT_SUPPORTED.
AC-17: Given an employee with none of the roles REFUND_AGENT and REFUND_SUPERVISOR, when they request
a refund, then the request is rejected with FORBIDDEN. Given a support agent who is not a supervisor,
when they approve or reject a refund, then the action is rejected with FORBIDDEN.
AC-18: Given any refund changes status, including its creation, then exactly one audit record is
written for that change, with the fields listed under Audit records.
AC-19: Given a refund becomes COMPLETED, then within 5 minutes the customer gets the email described
under Customer email. No email is sent when a refund becomes REJECTED or FAILED.
AC-20: Given a finance user asks for the export of 2026-10-29, then they get a CSV file with one row for
each refund that became COMPLETED between 2026-10-29T00:00:00Z inclusive and 2026-10-30T00:00:00Z
exclusive, with the columns listed under Daily export.
AC-21: Given a note of 501 characters, when a refund is requested, then the request is rejected with
NOTE_TOO_LONG.

Errors
Every error answer is JSON with two fields: code, one of the codes below, and message, an English
sentence for the agent. A rejected request creates nothing and changes nothing. When several errors
apply, the first in this list is returned.
- FORBIDDEN (HTTP 403): the employee lacks the role the action needs.
- PAYMENT_NOT_FOUND (HTTP 404): no payment has the given payment id.
- IDEMPOTENCY_KEY_REUSED (HTTP 409): the key was used within 24 hours for a different request.
- CURRENCY_NOT_SUPPORTED (HTTP 422): the payment's currency is not EUR, GBP or USD.
- PAYMENT_NOT_REFUNDABLE (HTTP 409): the payment is not a refundable payment.
- REFUND_WINDOW_CLOSED (HTTP 409): the payment settled more than 180 times 24 hours before the request.
- INVALID_AMOUNT (HTTP 400): the amount is not an integer of at least 1 cent.
- NOTE_TOO_LONG (HTTP 400): the note is longer than 500 characters.
- REFUND_EXCEEDS_BALANCE (HTTP 409): the amount is more than the refundable balance.
- REFUND_IN_PROGRESS (HTTP 409): another refund of the payment is SUBMITTED.
- SELF_APPROVAL_NOT_ALLOWED (HTTP 403): the approver or rejecter requested the refund.

API
- POST /payments/{paymentId}/refunds, with the body fields amount, reasonCode, note and
  idempotencyKey (note may be absent), creates a refund and answers 201 with it.
- POST /refunds/{refundId}/approve and POST /refunds/{refundId}/reject, each with the body field note
  (which may be absent), are for supervisors and answer 200 with the refund.
- GET /payments/{paymentId}/refunds answers 200 with the payment's refunds, newest first.
- A refund in an answer has the fields refundId, paymentId, amount, currency, status, reasonCode, note,
  requestedBy, requestedAt, decidedBy, decidedAt, declineCode and rejectionReason. A field without a
  value is null.

Audit records
Each audit record holds an audit id (a UUID), the refund id, the payment id, the employee id of whoever
caused the change (SYSTEM for the expiry job and for gateway answers), the previous status (null for
the creation), the new status, the amount, the currency, the reason code and the timestamp. Audit
records are append-only: never updated, never deleted, and kept for 7 years.

Customer email
The email goes to the address on the customer's account, in the account's language: English, German or
French, and English when none is set. It states the payment id, the refunded amount with its currency,
the refundable balance left, and that the money reaches the card within 5 to 10 business days. It shows
no digits of the card number.

Daily export
The columns, in this order: refundId, paymentId, completedAt, amount, currency, reasonCode,
requestedBy and approvedBy, which is empty when the refund needed no approval. The file is UTF-8 and
comma-separated, has a header row, and is named refunds-YYYY-MM-DD.csv after the exported date.

Performance
Creating, approving or rejecting a refund answers within 2 seconds for 95% of the requests of a day,
measured at the API, the gateway call included.

Out of scope
- Refunds of bank transfers, wallets and vouchers.
- Changes to the PaymentGateway.
- Chargebacks and disputes.
- Refunds customers request themselves: only employees request refunds.
- Currency conversion.
