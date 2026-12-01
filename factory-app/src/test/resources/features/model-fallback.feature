@phase2
Feature: Model fallback within a category
  An agent calls its own model first. When that model is down, rate-limited, refusing the key,
  missing, or out of its token or dollar budget or the agent's dollar budget on it, the call moves to
  the next model its category lists as a fallback. A bad answer does not move it: the step's retries
  handle that. Every attempt records the model that answered, what the others did, and what its
  calls cost at the models' prices.

  Scenario: design falls back to the local model when Anthropic is overloaded
    Given work "FBK-1" has requirements "Must charge in EUR. AC-1: the charge is in EUR."
    And the judge answers "READY"
    And Anthropic is overloaded
    And the local design fallback names the components "Billing"
    When the run for work "FBK-1" starts
    Then the run is "completed"
    And step "design.components" was answered by "qwen3.6:35b-a3b-coding-mtp-q4_K_M"
    And step "design.components" routed "claude-sonnet-5-5:provider-unavailable, qwen3.6:35b-a3b-coding-mtp-q4_K_M:served"
    And model "claude-sonnet-5-5" is counted 1 time at step "design.components" with outcome "failed-provider-unavailable"
    And model "qwen3.6:35b-a3b-coding-mtp-q4_K_M" is counted 1 time at step "design.components" with outcome "served"

  Scenario: a model over its token budget is skipped without being called
    Given work "FBK-2" has requirements "Must charge in EUR. AC-1: the charge is in EUR."
    And the judge answers "READY"
    And model "claude-sonnet-5-5" has spent its token budget for this minute
    And the local design fallback names the components "Billing"
    When the run for work "FBK-2" starts
    Then the run is "completed"
    And Anthropic was not called
    And step "design.components" routed "claude-sonnet-5-5:budget, qwen3.6:35b-a3b-coding-mtp-q4_K_M:served"
    And model "claude-sonnet-5-5" is counted 1 time at step "design.components" with outcome "skipped-budget"

  Scenario: a model over its dollar budget for the day is skipped without being called
    Given work "FBK-6" has requirements "Must charge in EUR. AC-1: the charge is in EUR."
    And the judge answers "READY"
    And model "claude-sonnet-5-5" has spent its dollar budget for today
    And the local design fallback names the components "Billing"
    When the run for work "FBK-6" starts
    Then the run is "completed"
    And Anthropic was not called
    And step "design.components" routed "claude-sonnet-5-5:budget, qwen3.6:35b-a3b-coding-mtp-q4_K_M:served"
    And step "design.components" cost 0.0 US dollars

  Scenario: a model over its agent's dollar budget for the day is skipped without being called
    Given work "FBK-9" has requirements "Must charge in EUR. AC-1: the charge is in EUR."
    And the judge answers "READY"
    And agent "design.components" has spent its dollar budget on model "claude-sonnet-5-5" for today
    And the local design fallback names the components "Billing"
    When the run for work "FBK-9" starts
    Then the run is "completed"
    And Anthropic was called 2 times
    And step "design.components" routed "claude-sonnet-5-5:budget, qwen3.6:35b-a3b-coding-mtp-q4_K_M:served"
    And step "design.components" cost 0.0 US dollars

  Scenario: a call whose next request could pass its agent's per-call limit moves on without sending it
    Given work "FBK-10" has requirements "Must charge in EUR. AC-1: the charge is in EUR."
    And the judge answers "READY"
    And the design model reads board entry 1 using 1000 prompt and 15000 completion tokens
    And the local design fallback names the components "Billing"
    When the run for work "FBK-10" starts
    Then the run is "completed"
    And Anthropic was called 3 times
    And step "design.components" routed "claude-sonnet-5-5:cost-budget, qwen3.6:35b-a3b-coding-mtp-q4_K_M:served"
    And step "design.components" cost 0.152 US dollars
    And model "claude-sonnet-5-5" is counted 1 time at step "design.components" with outcome "failed-cost-budget"
    And a guardrail violation is counted for rule "cost-budget"

  Scenario: every call's cost is counted from the tokens it used
    Given work "FBK-7" has requirements "Must charge in EUR. AC-1: the charge is in EUR."
    And the judge answers "READY"
    And the design model names the components "Billing" using 1000 prompt and 500 completion tokens
    When the run for work "FBK-7" starts
    Then the run is "completed"
    And step "design.components" was answered by "claude-sonnet-5-5"
    And step "design.components" cost 0.007 US dollars
    And model "claude-sonnet-5-5" is counted 0.007 US dollars at step "design.components"

  Scenario: a call that read most of its prompt from the cache is costed at the cache prices
    Given work "FBK-8" has requirements "Must charge in EUR. AC-1: the charge is in EUR."
    And the judge answers "READY"
    And the design model names the components "Billing" using 100 prompt and 500 completion tokens, 800 read from the cache and 100 written to it
    When the run for work "FBK-8" starts
    Then the run is "completed"
    And step "design.components" was answered by "claude-sonnet-5-5"
    And step "design.components" cost 0.00553 US dollars
    And model "claude-sonnet-5-5" is counted 0.00553 US dollars at step "design.components"
    And model "claude-sonnet-5-5" is counted 100 input tokens at step "design.components"
    And model "claude-sonnet-5-5" is counted 800 cache_read tokens at step "design.components"
    And model "claude-sonnet-5-5" is counted 100 cache_write tokens at step "design.components"

  Scenario: a judge with no fallbacks retries its own model, then escalates
    Given work "FBK-3" has requirements "Must charge in EUR. AC-1: the charge is in EUR."
    And the judge's provider is unavailable 3 times
    When the run for work "FBK-3" starts
    Then the run is "escalated"
    And step "readiness" was attempted 3 times
    And 3 attempts at step "readiness" are counted with outcome "transient"
    And model "qwen3:8b-q4_K_M" is counted 3 times at step "readiness" with outcome "failed-provider-unavailable"
    And Anthropic was not called

  Scenario: a rejected key sends the next run straight to the fallback
    Given work "FBK-4" has requirements "Must charge in EUR. AC-1: the charge is in EUR."
    And work "FBK-5" has requirements "Must refund in EUR. AC-1: the refund is in EUR."
    And the judge answers "READY"
    And Anthropic rejects the API key
    And the local design fallback names the components "Billing"
    And the run for work "FBK-4" has completed
    And the judge answers "READY"
    And the local design fallback names the components "Ledger"
    When the run for work "FBK-5" starts
    Then the run is "completed"
    And Anthropic was called 1 time
    And step "design.components" routed "claude-sonnet-5-5:cooling, qwen3.6:35b-a3b-coding-mtp-q4_K_M:served"
