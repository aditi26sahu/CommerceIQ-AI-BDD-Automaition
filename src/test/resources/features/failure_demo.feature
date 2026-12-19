@demo @ui
Feature: Deliberate BDD failure evidence
  # This scenario is excluded by the default tag filter. It intentionally fails.
  Scenario: Demonstrate screenshot and AI triage without masking a failed assertion
    Given the shopper opens the catalog
    When the shopper adds "MUG" to the cart 1 time
    Then the cart total is 1 minor units
