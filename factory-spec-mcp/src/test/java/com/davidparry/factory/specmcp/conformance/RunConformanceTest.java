package com.davidparry.factory.specmcp.conformance;

import org.junit.platform.suite.api.ConfigurationParameter;
import org.junit.platform.suite.api.IncludeEngines;
import org.junit.platform.suite.api.SelectPackages;
import org.junit.platform.suite.api.Suite;

import static io.cucumber.junit.platform.engine.Constants.GLUE_PROPERTY_NAME;
import static io.cucumber.junit.platform.engine.Constants.PLUGIN_PROPERTY_NAME;

/**
 * Runs the spec harness's behavior specs for the tools this server presents, each scenario against its own
 * project and its own server, spoken to over MCP.
 */
@Suite
@IncludeEngines("cucumber")
@SelectPackages("conformance")
@ConfigurationParameter(key = GLUE_PROPERTY_NAME, value = "com.davidparry.factory.specmcp.conformance")
@ConfigurationParameter(key = PLUGIN_PROPERTY_NAME, value = "summary")
class RunConformanceTest {
}
