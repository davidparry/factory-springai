Feature: Project inspection
  project_inspect reads how the project builds and which test frameworks it runs, without running anything,
  so the factory knows what to set up before it writes a test. step_definitions_find matches every step of a
  unit's feature files the way Cucumber does, and get_tdd_state reports the phase the test runs left. None of
  these tools writes a file or starts a process.

  Scenario: A Maven project without Cucumber has one gap and the recipe that closes it
    Given a project file "pom.xml" containing:
      """
      <project>
        <groupId>com.shop</groupId>
        <artifactId>shop</artifactId>
        <dependencies>
          <dependency>
            <groupId>org.junit.jupiter</groupId>
            <artifactId>junit-jupiter</artifactId>
            <scope>test</scope>
          </dependency>
        </dependencies>
      </project>
      """
    And a project file "src/main/java/com/shop/Cart.java" containing:
      """
      package com.shop;

      public class Cart {
      }
      """
    When the project is inspected
    Then the project has 1 unit
    And unit "." is built by "pom.xml" in the "maven" ecosystem
    And unit "." runs the unit framework "junit-jupiter"
    And unit "." has the gaps "bdd-missing"
    And unit "." is offered the recipes "maven-cucumber"
    And unit "." has the base package "com.shop"

  Scenario: A root without a build file has nothing to set up
    When the project is inspected
    Then the project has 0 units
    And the next step contains "No build file was found at this root"

  Scenario: A step no definition matches is listed with its scenario
    Given a project file "pom.xml" containing:
      """
      <project>
        <dependencies>
          <dependency>
            <groupId>io.cucumber</groupId>
            <artifactId>cucumber-java</artifactId>
            <scope>test</scope>
          </dependency>
        </dependencies>
      </project>
      """
    And a project file "src/test/java/com/shop/CartSteps.java" containing:
      """
      package com.shop;

      public class CartSteps {

          @Given("a cart with {int} items")
          public void cart(int items) {
          }
      }
      """
    And a project file "src/test/resources/features/cart.feature" containing:
      """
      Feature: Cart

        Scenario: Pay
          Given a cart with 2 items
          When I pay
      """
    When the step definitions are matched
    Then 1 step is missing
    And the step "I pay" of scenario "Pay" is missing

  Scenario: Without a recorded run the phase is START
    When the TDD state is read
    Then the phase is "START"

  Scenario: The phase is the newest entry of the current session
    Given the persisted TDD phase is "RED"
    When the TDD state is read
    Then the phase is "RED"
    And the next step contains "the bar stays RED"
