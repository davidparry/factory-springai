@phase6 @wip
Feature: Intake
  Work arrives as an application event, or as an Alertmanager webhook for health and guardrail
  alerts. Both are authenticated and both are idempotent on fingerprint.

  Scenario: an application event is accepted and enqueued
    Given an authenticated application event for "REQ-1"
    When the event is received
    Then the caller gets 2xx without waiting for the LLM
    And the run is enqueued

  Scenario: a redelivered alert is ignored
    Given an Alertmanager v4 payload with fingerprint "abc123" has already been handled
    When the same payload is delivered again
    Then the caller gets 2xx
    And no second run is enqueued

  Scenario: an unauthenticated webhook is rejected
    Given an Alertmanager v4 payload with a bad token
    When the payload is delivered
    Then the caller gets 401
    And nothing is enqueued
