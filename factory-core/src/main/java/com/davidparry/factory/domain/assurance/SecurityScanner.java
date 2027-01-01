package com.davidparry.factory.domain.assurance;

/** Gathers the deterministic security evidence of one repository, named by a path or a URL. */
@FunctionalInterface
public interface SecurityScanner {

    SecurityEvidence scan(String repository);
}
