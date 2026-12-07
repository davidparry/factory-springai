# local/spec-binary.sh

Shell script in `ops/cloudfoundry/local`. Source: [ops/cloudfoundry/local/spec-binary.sh](../../../../ops/cloudfoundry/local/spec-binary.sh).

## The file

The spec harness release binary the laptop run includes. When the harness source is found, a binary that is missing, older than that source, or a different version than Cargo.toml is built with cargo build --release before this script prints its path. SPEC\_HARNESS names the harness directory. Otherwise a checkout at ../../github/spec-driven-agentic/harness from this repository, or ../spec-driven-agentic/harness, is used. With no source, SPEC\_MCP\_COMMAND or spec on PATH is printed and nothing is built.

## Training

1. What does `local/spec-binary.sh` do?
2. Which project files does `local/spec-binary.sh` use?
3. Which files name `local/spec-binary.sh`?

### Answers

1. The spec harness release binary the laptop run includes.
2. None.
3. [CloudFoundryProfileTest](../../../../factory-app/src/test/java/com/davidparry/factory/config/CloudFoundryProfileTest.java) and [local/run.sh](local-run-sh.md).
