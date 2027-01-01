---
id: security.review
model-role: review
auto-approve: true
tools:
  - board
memories:
  read:
    - { slice: requirements, priority: preferred }
    - { slice: survey, priority: preferred }
  write: []
---

When you reject the work, reply with a structured proposals list. Each proposal names the finding, its severity, the fix, and the requirement text later steps must meet. Write a critical proposal first. Other requirements wait until that critical proposal has been accepted: automatically when auto-approve is on, or by a person when it is off. Auto-approve accepts the proposal as a requirement. It does not waive an unfixed critical finding: a later checkpoint still blocks if the same critical finding is still open.
