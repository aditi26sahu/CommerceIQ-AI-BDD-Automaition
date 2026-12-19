@ui @regression
Feature: Reliable storefront shopping and checkout
  As an online shopper
  I want accurate prices and order confirmation
  So that my purchase is consistent across the storefront and backend

  Background:
    Given the shopper opens the catalog

  @smoke @e2e @api @db
  Scenario: Confirm a multi-item checkout across UI, API and SQL
    When the shopper adds these items to the cart:
      | sku | quantity |
      | BAG | 1        |
      | MUG | 2        |
    Then the cart contains 2 units of "MUG"
    And the cart total is 759700 minor units
    When the shopper checks out with a generated email
    Then the storefront confirms the order
    And the cart is empty and checkout is disabled
    When the order API retrieves the confirmed order
    Then the API returns HTTP 200
    And the order matches its JSON schema and totals 759700 minor units
    And the database stores a confirmed order totaling 759700 minor units
    And the database contains these exact order items:
      | sku | quantity | unit_cents |
      | BAG | 1        | 499900     |
      | MUG | 2        | 129900     |

  @search
  Scenario Outline: Filter the catalog by product search
    When the shopper searches for "<term>"
    Then the visible product SKUs are "<skus>"

    Examples:
      | term         | skus     |
      | travel       | BAG      |
      | TECH         | KEY,SOLD |
      | missing item |          |

  @negative
  Scenario: Inventory and cart controls prevent invalid purchases
    Then the shopper cannot add the sold out product "SOLD"
    And the cart is empty and checkout is disabled
    When the shopper adds "KEY" to the cart 2 times
    And the shopper removes one "KEY" from the cart
    Then the cart contains 1 unit of "KEY"
    And the cart total is 699900 minor units
    When the shopper removes one "KEY" from the cart
    Then the cart is empty and checkout is disabled

  @negative
  Scenario: Invalid email preserves cart contents
    When the shopper adds "MUG" to the cart 1 time
    And the shopper attempts checkout with email "not-an-email"
    Then the storefront displays error "Enter a valid email address."
    And the cart contains 1 unit of "MUG"
    And the cart total is 129900 minor units

  @mobile @smoke
  Scenario: Complete a responsive mobile purchase
    Then the viewport is responsive without horizontal overflow
    When the shopper adds "MUG" to the cart 1 time
    And the shopper checks out with a generated email
    Then the storefront confirms the order
    And the viewport is responsive without horizontal overflow
