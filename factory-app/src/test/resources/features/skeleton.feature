@phase1
Feature: Skeleton and observability
  The acceptance layer itself has to be trustworthy before it is used to specify the workflow:
  a real application context, a real scrape, and application meters that reach Prometheus.

  Scenario: guardrail violations reach the Prometheus scrape under their documented name
    Given the factory application is running on the local profile
    When a guardrail violation is recorded for step "decision" and rule "tool-min"
    And the metrics endpoint is scraped
    Then the scrape contains "app_ai_guardrail_violation_total"
    And the scrape contains "rule=\"tool-min\""

  Scenario: every meter is stamped with the application and cloud it came from
    Given the factory application is running on the local profile
    When a guardrail violation is recorded for step "design" and rule "tool-max"
    And the metrics endpoint is scraped
    Then the scrape contains "application=\"factory-springai\""
    And the scrape contains "cloud=\"local\""
