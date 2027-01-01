Feature: Source reading
  source_outline gives a unit's conventions, for its languages and the frameworks found in it, then the
  declarations of each of its sources with the line each starts on, so an agent sees where code lives and
  which type already holds a responsibility without reading every file. source_read gives lines of one of
  the unit's sources, test resources or feature files, or of its build file, and refuses every other path.
  Neither writes a file or starts a process.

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

          private final String label = "a { brace";

          public Cart(String owner) {
          }

          public int total() {
              return 0;
          }
      }
      """

  Scenario: The conventions come first, then each source's declarations with their lines
    When the sources of unit "." are outlined
    Then the conventions are for "java, junit-jupiter, dependencies"
    And the outline holds the files "src/main/java/com/shop/Cart.java"
    And the outline shows "com.shop.Cart" in "src/main/java/com/shop/Cart.java" declared as "public class Cart" on line 3 with the members:
      | 5: private final String label |
      | 7: public Cart(String owner)  |
      | 10: public int total()        |

  Scenario: Packages and types narrow the sources outlined
    Given a project file "src/main/java/com/shop/pay/Payment.java" containing:
      """
      package com.shop.pay;

      public record Payment(long cents) {
      }
      """
    When the sources of unit "." in the package "com.shop.pay" are outlined
    Then the outline holds the files "src/main/java/com/shop/pay/Payment.java"
    When the sources of unit "." declaring the type "com.shop.Cart" are outlined
    Then the outline holds the files "src/main/java/com/shop/Cart.java"

  Scenario: Lines of a source are read with the length of the file and where to read on
    When lines 10 to 12 of "src/main/java/com/shop/Cart.java" in unit "." are read
    Then the lines read are:
      """
          public int total() {
              return 0;
          }
      """
    And the file read has 13 lines
    And the next step contains "from 13"

  Scenario: A path outside the unit's roots, a hidden path and a climb out of the project are refused
    Given a project file "README.md" containing:
      """
      # shop
      """
    When reading "README.md" in unit "." fails
    Then the mutation error contains "is not a file source_read reads"
    When reading ".spec/state.json" in unit "." fails
    Then the mutation error contains "never a hidden path such as .git or .spec"
    When reading "../outside.txt" in unit "." fails
    Then the mutation error contains "is not a file source_read reads"
