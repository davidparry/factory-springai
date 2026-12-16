@phase2
Feature: Model fallback within a category
  Each step asks Embabel for its agent's role, and the factory's role resolver answers with the
  first model the category lists that is not cooling down and not over its token or dollar budget,
  or the agent's dollar budget on it. A call that fails because its model is down, rate-limited,
  refusing the key or missing puts the model on cooldown, and the step's retry runs on the next
  model. A bad answer does not move it: the step's retries handle that. Embabel prices every call
  from the tokens it used, and a budget counts a call once it has returned, so the call that
  crosses a budget is sent and the next one moves on.

  Scenario: design falls back to the local model when Anthropic is overloaded
    Given work "FBK-1" has requirements "Must charge in EUR. AC-1: the charge is in EUR."
    And the judge answers "READY"
    And Anthropic is overloaded
    And the local design fallback names the components "Billing"
    When the run for work "FBK-1" starts
    Then the run is "completed"
    And step "design.components" was attempted 2 times
    And step "design.components" was answered by "qwen3.6:35b-a3b-coding-mtp-q4_K_M"
    And model "claude-sonnet-5-5" is cooling down
    And 1 attempt at step "design.components" is counted with outcome "transient"

  Scenario: a model over its token budget is passed over without being called
    Given work "FBK-2" has requirements "Must charge in EUR. AC-1: the charge is in EUR."
    And the judge answers "READY"
    And model "claude-sonnet-5-5" has spent its token budget for this minute
    And the local design fallback names the components "Billing"
    When the run for work "FBK-2" starts
    Then the run is "completed"
    And Anthropic was not called
    And step "design.components" was answered by "qwen3.6:35b-a3b-coding-mtp-q4_K_M"

  Scenario: a model over its dollar budget for the day is passed over without being called
    Given work "FBK-6" has requirements "Must charge in EUR. AC-1: the charge is in EUR."
    And the judge answers "READY"
    And model "claude-sonnet-5-5" has spent its dollar budget for today
    And the local design fallback names the components "Billing"
    When the run for work "FBK-6" starts
    Then the run is "completed"
    And Anthropic was not called
    And step "design.components" was answered by "qwen3.6:35b-a3b-coding-mtp-q4_K_M"
    And step "design.components" cost 0.0 US dollars

  Scenario: a model over its agent's dollar budget for the day is passed over for that agent only
    Given work "FBK-9" has requirements "Must charge in EUR. AC-1: the charge is in EUR."
    And the judge answers "READY"
    And agent "design.components" has spent its dollar budget on model "claude-sonnet-5-5" for today
    And the local design fallback names the components "Billing" for "design.components" only
    When the run for work "FBK-9" starts
    Then the run is "completed"
    And Anthropic was called 3 times
    And step "design.components" was answered by "qwen3.6:35b-a3b-coding-mtp-q4_K_M"
    And step "design.risks" was answered by "claude-sonnet-5-5"

  Scenario: the call that crosses an agent's budget is sent, and the next run's call moves on
    Given work "FBK-10" has requirements "Must charge in EUR. AC-1: the charge is in EUR."
    And work "FBK-11" has requirements "Must refund in EUR. AC-1: the refund is in EUR."
    And agent "design.components" has spent 4.99 US dollars on model "claude-sonnet-5-5" today
    And the judge answers "READY"
    And the design model names the components "Billing" using 1000 prompt and 2000 completion tokens
    And the run for work "FBK-10" has completed
    And the judge answers "READY"
    And the local design fallback names the components "Refunds" for "design.components" only
    When the run for work "FBK-11" starts
    Then the run is "completed"
    And step "design.components" was answered by "qwen3.6:35b-a3b-coding-mtp-q4_K_M"
    And step "design.components" of work "FBK-10" cost 0.022 US dollars

  Scenario: every call's cost is counted from the tokens it used
    Given work "FBK-7" has requirements "Must charge in EUR. AC-1: the charge is in EUR."
    And the judge answers "READY"
    And the design model names the components "Billing" using 1000 prompt and 500 completion tokens
    When the run for work "FBK-7" starts
    Then the run is "completed"
    And step "design.components" was answered by "claude-sonnet-5-5"
    And step "design.components" cost 0.007 US dollars
    And Embabel counts 0.007 US dollars for the run

  Scenario: a judge with no fallbacks retries its own model, then escalates
    Given work "FBK-3" has requirements "Must charge in EUR. AC-1: the charge is in EUR."
    And the judge's provider is unavailable 3 times
    When the run for work "FBK-3" starts
    Then the run is "escalated" for "consecutive-failures"
    And step "readiness" was attempted 3 times
    And 3 attempts at step "readiness" are counted with outcome "transient"
    And model "qwen3:8b-q4_K_M" is cooling down
    And Anthropic was not called

  Scenario: a rejected key sends the retry to the fallback, and the next run straight there
    Given work "FBK-4" has requirements "Must charge in EUR. AC-1: the charge is in EUR."
    And work "FBK-5" has requirements "Must refund in EUR. AC-1: the refund is in EUR."
    And the judge answers "READY"
    And Anthropic rejects the API key
    And the local design fallback names the components "Billing"
    And the run for work "FBK-4" has completed
    And the judge answers "READY"
    And the local design fallback names the components "Refunds"
    When the run for work "FBK-5" starts
    Then the run is "completed"
    And Anthropic was called 1 time
    And step "design.components" was attempted 1 time
    And step "design.components" was answered by "qwen3.6:35b-a3b-coding-mtp-q4_K_M"
