Feature: Project changes
  The factory sets up a unit's tests, writes its feature files, test sources and production stubs, and runs
  its tests between its agents' turns; no agent is given these tools. Each changes only what it names: a
  recipe adds only what the unit's build lacks, a test source goes under a test root, a stub is a new
  production type whose every member throws, a stub method is added only to a type that exists and does not
  declare it, and the tests run only where the host allows it.

  Background:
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

  Scenario: A recipe adds what the build lacks once, and a second apply changes nothing
    When the recipe "maven-cucumber" is applied to unit "."
    Then the setup changed "pom.xml, src/test/java/com/shop/cucumber/RunCucumberTest.java, src/test/resources/junit-platform.properties"
    When the project is inspected
    Then unit "." has the gaps ""
    When the recipe "maven-cucumber" is applied to unit "."
    Then the setup changed ""

  Scenario: A scenario is added to a new feature file, retagged and deleted
    When the feature file "src/test/resources/features/cart.feature" is created for "Cart"
    And the scenario "Add a book" for "REQ-001" is added to "src/test/resources/features/cart.feature" with the steps:
      | Given an empty cart        |
      | When I add a book          |
      | Then the cart holds 1 book |
    And the scenario "Add a book" in "src/test/resources/features/cart.feature" is retagged "REQ-002"
    Then the project file "src/test/resources/features/cart.feature" reads:
      """
      Feature: Cart

        @REQ-002
        Scenario: Add a book
          Given an empty cart
          When I add a book
          Then the cart holds 1 book
      """
    When the scenario "Add a book" is deleted from "src/test/resources/features/cart.feature"
    Then the project file "src/test/resources/features/cart.feature" reads:
      """
      Feature: Cart
      """

  Scenario: A step that is not one Gherkin line is refused and the file stays as it was
    Given a project file "src/test/resources/features/cart.feature" containing:
      """
      Feature: Cart
      """
    When adding the scenario "Pay" for "REQ-001" to "src/test/resources/features/cart.feature" with the step "Pay for it" fails
    Then the mutation error contains "is not one Gherkin step"
    And the project file "src/test/resources/features/cart.feature" reads:
      """
      Feature: Cart
      """

  Scenario: A test source goes under the unit's test root, and its build file is out of reach
    When the test source "src/test/java/com/shop/CartTest.java" of unit "." is written as:
      """
      package com.shop;

      class CartTest {
      }
      """
    Then the project file "src/test/java/com/shop/CartTest.java" reads:
      """
      package com.shop;

      class CartTest {
      }
      """
    When writing the test source "pom.xml" of unit "." fails
    Then the mutation error contains "this path is neither"

  Scenario: A stub is a new production type whose methods throw until the code is written
    When the class stub "com.shop.Checkout" of unit "." is written with the method "pay" taking "long cents" and returning "boolean"
    Then the project file "src/main/java/com/shop/Checkout.java" contains:
      """
          public boolean pay(long cents) {
              throw new UnsupportedOperationException("not implemented: Checkout.pay");
          }
      """
    When writing the class stub "com.shop.Cart" of unit "." fails
    Then the mutation error contains "a stub is only ever a new type"

  Scenario: A stub method is added to a type that exists, and never twice
    When the method "count" returning "int" is added to "com.shop.Cart" of unit "."
    Then the project file "src/main/java/com/shop/Cart.java" reads:
      """
      package com.shop;

      public class Cart {

          public int count() {
              throw new UnsupportedOperationException("not implemented: Cart.count");
          }
      }
      """
    When adding the method "count" to "com.shop.Cart" of unit "." fails
    Then the mutation error contains "Cart.count() is declared already"
    When adding the method "count" to "com.shop.Ghost" of unit "." fails
    Then the mutation error contains "no top-level type com.shop.Ghost is declared there"

  Scenario: Where test runs are off nothing runs, and a person confirms the result
    When the tests of unit "." are run
    Then the run status is "unavailable"
    And the next step contains "a person runs them and confirms the result"
    When the TDD state is read
    Then the phase is "START"
