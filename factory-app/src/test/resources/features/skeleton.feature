@phase1
Feature: Skeleton and observability
  The acceptance layer itself has to be trustworthy before it is used to specify the workflow:
  a real application context, a real scrape, and application meters that reach Prometheus.

  Scenario: a guardrail's correction reaches the Prometheus scrape under its documented name
    Given the factory application is running on the local profile
    And the requirements of work "SKL-guardrail" say:
      """
      Must charge in EUR. AC-1: the charge is in EUR. Repository: https://github.com/davidparry/petstore-factory
      """
    And the decision model answers:
      """
      {"status":"READY","confidence":0.9,"missing":[],"criteriaChecklist":[],"rationale":"looks complete"}
      """
    When the "readiness" step runs on work "SKL-guardrail"
    And the metrics endpoint is scraped
    Then the scrape contains "app_ai_guardrail_violation_total"
    And the guardrail count for rule "ready-without-citation" rose by 1
    And the guardrail line for rule "ready-without-citation" contains "step=\"readiness\""
    And the guardrail line for rule "ready-without-citation" contains "outcome=\"corrected\""

  Scenario: every meter is stamped with the application and cloud it came from
    Given the factory application is running on the local profile
    And the requirements of work "SKL-tags" say:
      """
      Must charge in EUR. AC-1: the charge is in EUR. Repository: https://github.com/davidparry/petstore-factory
      """
    And the decision model answers:
      """
      {"status":"READY","confidence":0.9,"missing":[],"criteriaChecklist":[],"rationale":"looks complete"}
      """
    When the "readiness" step runs on work "SKL-tags"
    And the metrics endpoint is scraped
    Then the guardrail line for rule "ready-without-citation" contains "application=\"factory-springai\""
    And the guardrail line for rule "ready-without-citation" contains "cloud=\"local\""
