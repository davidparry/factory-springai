# CoverageGate

Build tool in `factory-app`, a single-file Java program that `java` runs from source. Source: [factory-app/src/coverage/CoverageGate.java](../../../../factory-app/src/coverage/CoverageGate.java).

## The tool

Fails the build when the aggregate JaCoCo report has a module below its line or branch floor, or a class below its line floor.

How the build runs it: the `coverage-gate` execution of `exec-maven-plugin` runs it in the `verify` phase of [factory-app/pom.xml](../../../../factory-app/pom.xml). Checks the aggregate report against the floors above, after report-aggregate writes it.

Properties: `-Dcoverage.gate.skip` (default `${backends.coverage.skip}`), `-Dcoverage.module.line` (default `0.95`), `-Dcoverage.module.branch` (default `0.85`) and `-Dcoverage.class.line` (default `0.90`).

## Training

1. What does `CoverageGate` do?
2. When does the build run `CoverageGate`?
3. Which properties control `CoverageGate`?

### Answers

1. Fails the build when the aggregate JaCoCo report has a module below its line or branch floor, or a class below its line floor.
2. The `coverage-gate` execution of `exec-maven-plugin` runs it in the `verify` phase of [factory-app/pom.xml](../../../../factory-app/pom.xml). Checks the aggregate report against the floors above, after report-aggregate writes it.
3. `-Dcoverage.gate.skip` (default `${backends.coverage.skip}`), `-Dcoverage.module.line` (default `0.95`), `-Dcoverage.module.branch` (default `0.85`) and `-Dcoverage.class.line` (default `0.90`).
