# Asking a person

`REQ-7` is ready, and `design.components` is on its third try. Each draft has failed its checks, and on the shipped settings the third failure in a row escalates the run with `consecutive-failures`. Your team wants a person to look first, and to send the agent back with a note when that helps. This lesson is the rule that does it, the request a person answers, and how the link reaches them.

## The rules live in the pack

A pack's `agent.md` may hold a `human` block beside its tools, skills and memories. [HumanBlock](chapters/adapter/agent/HumanBlock.md) reads it into [HumanRules](chapters/domain/agent/HumanRules.md) when the factory starts, and a key it does not know fails startup, as in the rest of the front matter. A pack without the block never asks. Six shipped packs have one, and all six reach the `sandbox` inbox through `default-inboxes`. The catalog pack asks when its step fails, such as when the sandbox directory cannot be created, and when its reply names an overlap with requirements already in the catalog. It also asks a person to confirm the requirements its step wrote, and design does not start until they do. `architecture.design-review` asks when its step fails, and when the review of the last round `factory.runs.max-design-review-rounds` allows still asks for changes. The factory marks that review `final`, and the page shows its findings: approve lets the components and the task plan stand and the technical design is written with the findings among its notes, needs-info has the review read the design again with the person's note, and reject ends the run. `design.technical` asks when its step fails, and when its design leaves a technology choice open. `tests.setup` asks when its step fails. `tests.unit` asks when its step fails, and when this host could not run the tests it wrote: the page asks the person to run them with the project's build tool and approve only when every new test fails and every test that passed before still passes. `architecture.review` asks when its step fails, and when the review of the last round `factory.runs.max-review-rounds` allows still asks for changes. The factory marks that review `final`, and the page shows its findings: approve lets the scenarios, tests, stubs and methods stand and completes the run, needs-info has the review read them again with the person's note, and reject ends the run. The other shipped packs never ask.

```yaml
human:
  notify: [design-review]          # inboxes for every rule without its own list
  expires: 72h                     # how long a link stays open
  max-reruns: 2                    # send-backs of one step before the next rule escalates instead
  ask:
    - when: { tries: 3, kinds: [semantic] }
    - when:
        output:
          properties:
            components:
              contains: { properties: { name: { const: Ledger } }, required: [name] }
      page: |
        **{{agent}}** named **{{output/components/0/name}}** on **{{work}}**, and a ledger needs a person's approval.

        {{output}}
      outcomes: [approve, needs-info, reject]
    - when: failed
      notify: [on-call]
```

After each try of the step, the rules are checked in the order they are written, and the first that holds asks a person. There are five conditions:

- `always` holds after every successful try. "This agent must always have a person" is one rule: `- when: always`.
- `output` holds after a successful try whose result matches the JSON Schema, draft 2020-12. Use `const`, `enum`, `minimum`, `exclusiveMaximum` or `pattern` for a value, and `required`, `minItems` or `contains` for a shape.
- `confirm` is not checked after a try. It holds before the first design step while an ask the catalog step recorded in the checkout's catalog is not yet confirmed and ready, and only the catalog pack's `confirm` rule is read. Without one, such a run escalates with `unconfirmed-catalog`.
- `tries: N` holds on the Nth failed try in a row since the last success or decision, and it gives the step N tries whatever the global retry settings say. `kinds` narrows the failures it counts to `semantic`, an output that failed its checks, or `transient`, a provider error or a timeout. It counts both when left out.
- `failed` holds where the step would otherwise end the run: `failed`, or `escalated` with `consecutive-failures`. For readiness it also covers running out of clarification rounds.

A run that stops for a budget, the run deadline, the kill switch or a screen refusal never asks. Those end the run before any rule is read.

A rule may also set its page, its outcomes, its answer form, its `ui` hints and its own `notify` list. The page is Markdown with `{{work}}`, `{{agent}}`, `{{step}}`, `{{reason}}`, `{{tries}}`, `{{output}}` and JSON Pointers into the output such as `{{output/missing}}`. Only the pack's own words are read as Markdown. A value from the board goes in as escaped text, so a model's output cannot add a link, an image or markup. A rule that sets none of these gets the defaults for its side. A review rule (`always`, `output`, `confirm`) offers `approve`, `needs-info` and `reject`. A failure rule (`tries`, `failed`) offers `proceed`, `needs-info` and `reject`. Both default to one comment field, which `needs-info` requires. `answer` adds fields as JSON Schema properties, and `required-for` names the fields an outcome needs:

```yaml
      answer:
        properties:
          comment: { type: string, title: Your answers, maxLength: 4000 }
        required-for:
          needs-info: [comment]
      ui:
        comment: { widget: textarea, placeholder: One answer per question }
```

Startup refuses a rule that can never fire, such as a review rule after `always` or a second `failed`. It also refuses an outcome from the other side, a rule whose only way forward is `reject`, a schema that does not compile or names a remote `$ref`, an unknown placeholder, an inbox the environment does not define, and a rule that reaches nobody, because neither it, its pack nor `default-inboxes` names an inbox. The memory selector and the improvement agents cannot have the block, because no run waits on them. An improvement draft may not edit an `agent.md`, so a model cannot add, loosen or drop a rule.

## What a decision does

While a request is open, the run is `waiting` with reason `awaiting-approval` for a review rule or `awaiting-decision` for a failure rule, interrupted inside the graph's `await-person` node. A later pass that finds no decision waits there again, and sends no link a second time. The pass after a decision reads it from the board and resumes the run inside `await-person` with it, and [HumanGate](chapters/domain/run/HumanGate.md) routes on from it:

- `approve` lets the output stand, and the run moves on.
- `proceed` runs the failed step again with fresh counts. The board leaves out its earlier attempts.
- `needs-info` does the same, with the person's note as the step's retry note, so the next try reads it. A pack with a `human` block also reads the `human-decisions` slice.
- `reject` ends the run `failed` with `rejected-by-person`.

A rule that holds on a step a person has already sent back `max-reruns` times escalates the run with `reruns-exhausted` instead of asking again. A request is checked for expiry on the run's next pass, which escalates with `decision-expired`. Nothing sweeps a run nobody touches. `factory.runs.max-duration` does not count the time a run spends waiting for a decision. It still counts the time spent waiting for clarification answers.

A decision records its outcome, its note, its time, and who it came from ([HumanDecision](chapters/domain/run/HumanDecision.md)). Each of a request's inboxes is sent a link of its own ([HumanLink](chapters/domain/run/HumanLink.md)), so a decision through a link records `inbox:<name>`: the inbox the link went to, not who opened it. An answer through the admin API records `person:<name>` for a person's own token under `factory.admin.people`, `person:admin` for the shared `factory.admin.token`, and `person:local` while the API is open.

The catalog pack's `confirm` rule is the approval the spec server's mark depends on. After the catalog step writes requirements into a checkout's catalog, through the spec server and as `automatic`, design waits until a person approves this request. Only then does the factory send the spec server `by: user` for each requirement the server accepted or left pending, and confirm the ask. An approval is of what its page showed. Once a step has run after it, an ask a later step leaves not confirmed or not ready, such as one the technical design wrote a requirement under that the server held back, waits for a new confirm request, and nothing is marked `user` until a person approves that one. `acceptance.by: user` in the catalog therefore means a person approved a confirm request that showed the requirement, and the board's decision says who. [Who checks the factory's assumptions](asdlc-verification.md) shows what that mark does and does not prove.

## The link and the page

A request's link is `factory.hitl.link-base`, then `#`, then a GUID. The fragment never reaches a server, and the board keeps only the GUID's SHA-256, in the [HumanRequest](chapters/domain/run/HumanRequest.md) and in the name of the link's index work. The page is `factory-hitl-ui`, its own React app. It moves the GUID from the address bar into the tab's session, so a refresh still opens the request. It shows the request's page in a sanitized `div`, the answer form, and one button per outcome. A draft is kept in the browser until it is sent.

[HitlController](chapters/hitl/HitlController.md) is the page's whole API, with the GUID as a bearer token:

- `GET /api/hitl/request` returns the request: its status, title, page, form, outcomes, expiry, and the decision once there is one. Reading never writes.
- `POST /api/hitl/request/answer` takes the answer as JSON, up to 32 KB, with an `Idempotency-Key`. The first answer is recorded and the run goes on, with `202`. The same key and body again is `200` with the same decision, and the same key with another answer is `422`. An answer outside the form is `422` with each field's JSON Pointer. A request already answered, or a run that has moved on, is `409`. An expired one is `410`. Every unknown or malformed link is the same `404`.

On Cloud Foundry the page is an nginx app on a public route. It forwards only those two calls, over the factory's internal route, which a network policy lets only that app reach. [Cloud Foundry](cloud-foundry.md#the-request-page) deploys both.

## Telling people

`agent.md` says who hears about a request, by inbox name. The environment says how each name is reached, under `factory.hitl.inboxes`. `default-inboxes` covers a rule whose pack names none. Secrets are named, not written: each `*-secret` is resolved through the deployment's [SecretSource](chapters/domain/run/SecretSource.md), and email addresses stay in this configuration, never on the board.

```yaml
factory:
  hitl:
    link-base: https://hitl.example.com/r
    default-inboxes: [design-review]
    inboxes:
      design-review:
        type: slack                        # an incoming webhook; the URL is the secret
        url-secret: FACTORY_SLACK_DESIGN_REVIEW
      on-call:
        type: teams                        # a Workflows webhook that accepts only this app's token
        url-secret: FACTORY_TEAMS_ON_CALL
        entra:
          tenant-id: 11111111-2222-3333-4444-555555555555
          client-id: 66666666-7777-8888-9999-000000000000
          client-secret: FACTORY_ENTRA_CLIENT_SECRET
      product-owners:
        type: email
        transport: smtp                    # Boot's spring.mail relay; graph for Microsoft 365
        from: factory@example.com
        to: [product-owners@example.com]   # a distribution list
        events: [opened, decided]
      relay:
        type: webhook                      # CloudEvents, signed per Standard Webhooks
        url-secret: FACTORY_HITL_RELAY_URL
        signing-secret: FACTORY_HITL_RELAY_SIGNING
      bus:
        type: status-topic                 # puts the link on the status notice
```

A notice carries only fixed facts: whether a review or a decision is needed, the agent, the step, the work, the rule that fired, the expiry, and a button with the link. The model's output, the requirements and any answer stay behind the link. `events` defaults to `opened`. A `decided` notice says what was decided, never by whom.

- `slack` posts to an incoming webhook, with unfurling off.
- `teams` posts an Adaptive Card 1.5 to a workflow, with a client-credentials token for `https://service.flow.microsoft.com//.default`, so the URL alone cannot post.
- `email` sends text and HTML with `Auto-Submitted: auto-generated`, and no images or tracking. `smtp` uses `spring.mail.*`. `graph` calls Microsoft Graph's `sendMail` as the `from` mailbox, with the inbox's `entra` app.
- `webhook` posts a CloudEvents 1.0 body, `com.davidparry.factory.human.request.opened` or `.decided`, signed with `webhook-id`, `webhook-timestamp` and `webhook-signature`. This is the way to any bus or relay.
- `status-topic` adds the link to the run's status notice on Kafka, SNS or Pub/Sub. Without it, the notice names the request and carries no link.
- `memory` keeps the notices in the process, where the tests read them. It sends nothing.

The process that opens a request sends the link, right after the request is on the board, because the GUID is never stored. A send never slows or fails the run. [InboxNotifier](chapters/adapter/human/InboxNotifier.md) paces each Slack and Teams inbox to its service's rate. It retries with backoff and jitter, honours `Retry-After`, and stops after 15 minutes or at the expiry. It does not retry an error that cannot succeed, such as HTTP 400, 401, 403 or 404, or SMTP 5xx. Startup checks that every URL is https, or http on a loopback address, that a Slack URL is on `hooks.slack.com`, that every named secret resolves, and that an `entra` block is complete. Logs name the request and the inbox, never the link or a URL.

Anyone who gets the notice can open the link and answer once, and the decision names only the inbox, so send it to a private channel or a distribution list. Mail and chat link scanners open links too. Opening changes nothing, and the link expires.

### Setting up each inbox

**Slack.** Create a Slack app for the workspace, turn on Incoming Webhooks, and add a webhook to a private channel. Keep the URL in the secret the inbox names. Leave Interactivity off: with it on, Slack also sends the factory a payload for each button press that it would have to acknowledge.

**Teams.** In the channel's Workflows, start from the trigger "When a Teams webhook request is received", and post the request's `attachments[0].content` as an Adaptive Card. Set who may trigger it to "Specific users in my tenant", and add the object ID of the factory's Entra app. Keep the workflow's URL in the inbox's `url-secret`. Posts appear as the Flow bot. Give the workflow co-owners, so it keeps running when its owner leaves.

**The Entra app, and Graph mail.** Register one app in the tenant, give it a client secret, and keep that secret in the `entra` block's `client-secret`. Teams needs no API permission on the app. An `email` inbox on `graph` needs `Mail.Send`. Grant it with Exchange RBAC for Applications, as the `Application Mail.Send` role on a management scope that holds only the `from` mailbox. Do not also grant the tenant-wide `Mail.Send` in Entra: the two grants add up, and the app could then send as anyone. Exchange Online turns off SMTP basic auth for existing tenants at the end of December 2026, so a Microsoft 365 mailbox needs `graph`.

## What you see

The admin UI's work page lists each request under "Requests for a person": its rule, its reason, its outcomes, the decision, and each inbox's deliveries with attempts and error. For an open request, "New link" sends each of the rule's inboxes a new link of its own, and shows one more, issued to the person whose admin token asked, which records `person:<name>`. The old links stop working. Use it for a notice that failed, or to try a request yourself. The decision's `decidedBy` is in the API's JSON. The work page does not show it yet. `GET /api/admin/works/{work}/human-requests` and `POST /api/admin/works/{work}/human-requests/{id}/link` are the API behind it. `app.ai.human.request`, `app.ai.human.decision`, `app.ai.human.notice` and the `app.ai.human.wait` timer count requests, decisions, deliveries and how long a run waited. [Human review](chapters/files/features/human-review-feature.md) is the specification.

## Exercise

`design.components` has `- when: { tries: 3 }` and notifies `design-review`, a Slack inbox. The third draft fails its checks. The Slack webhook answers 404, because the channel's webhook was removed.

Decide the run's status, what the person in that channel sees, and how you get them the request.

### Answer

The run is `waiting` with reason `awaiting-decision`, after 3 attempts, whatever the global retry settings say. Nobody in the channel sees anything. A 404 is not retried, and the work page shows the delivery as failed with `http-404`. Point the inbox's secret at a working webhook and restart, so the next notice can go through. Then press "New link" on the work page, which sends a new link and makes the first one useless. If the person picks `needs-info` with a note, the step runs again with that note as its retry note. If nobody answers within 72 hours, the next pass escalates the run with `decision-expired`.
