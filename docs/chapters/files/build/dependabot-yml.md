# dependabot.yml

YAML file in `.github`. Source: [.github/dependabot.yml](../../../../.github/dependabot.yml).

## The file

Weekly updates for the Maven reactor, both UIs, and the GitHub Actions the workflows pin.

Keys:

- `version` = `2`
- `updates`
- `updates[].package-ecosystem` = `maven`
- `updates[].directory` = `/`
- `updates[].schedule`
- `updates[].package-ecosystem` = `npm`
- `updates[].directory` = `/factory-admin-ui`
- `updates[].schedule`
- `updates[].package-ecosystem` = `npm`
- `updates[].directory` = `/factory-hitl-ui`
- `updates[].schedule`
- `updates[].package-ecosystem` = `github-actions`
- `updates[].directory` = `/`
- `updates[].schedule`

## Training

1. What is `dependabot.yml` for?
2. Which top-level keys does `dependabot.yml` set?
3. Which file reads the values `dependabot.yml` sets?

### Answers

1. Weekly updates for the Maven reactor, both UIs, and the GitHub Actions the workflows pin.
2. `version`, `updates`.
3. [hitl/manifest.yml](../cloudfoundry/hitl-manifest-yml.md) and [manifest.yml](../cloudfoundry/manifest-yml.md) reads `((version))` from it.
