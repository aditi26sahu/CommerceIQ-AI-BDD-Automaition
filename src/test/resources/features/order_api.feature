@api @regression
Feature: Transactional order service
  As a commerce service consumer
  I want valid orders to be saved exactly once
  So that invalid requests and duplicates never corrupt order state

  @smoke @contract
  Scenario: Catalog returns the seeded stock contract
    When the catalog API is queried
    Then the API returns HTTP 200
    And the catalog contains 4 products and "SOLD" has zero stock

  @contract @db @smoke
  Scenario: Server calculates the purchase total and persists the confirmed order
    Given a new checkout request for "KEY" with quantity 2
    When the checkout API receives the request
    Then the API returns HTTP 201
    And the order matches its JSON schema and totals 1399800 minor units
    And the database stores a confirmed order totaling 1399800 minor units
    And the database contains these exact order items:
      | sku | quantity | unit_cents |
      | KEY | 2        | 699900     |

  @negative @db
  Scenario Outline: Reject invalid order data without persistence
    Given a new checkout request for "<sku>" with quantity <quantity>
    When the checkout API receives the request
    Then the API returns HTTP <http>
    And the API returns error "<error>"
    And no order is persisted for the request

    Examples:
      | sku     | quantity | http | error        |
      | SOLD    | 1        | 409  | OUT_OF_STOCK |
      | UNKNOWN | 1        | 400  | UNKNOWN_SKU  |
      | MUG     | 0        | 400  | INVALID_CART |
      | MUG     | 6        | 400  | INVALID_CART |

  @negative @db
  Scenario: Reject a mixed valid and sold-out cart atomically
    Given a new checkout request containing:
      | sku  | quantity |
      | BAG  | 1        |
      | SOLD | 1        |
    When the checkout API receives the request
    Then the API returns HTTP 409
    And the API returns error "OUT_OF_STOCK"
    And no order is persisted for the request

  @negative
  Scenario: A missing order is not fabricated
    When the order API retrieves an unknown order
    Then the API returns HTTP 404
    And the API returns error "ORDER_NOT_FOUND"

  @concurrency @db
  Scenario: Duplicate checkout remains idempotent and detects a changed request
    Given a new checkout request for "MUG" with quantity 2
    When two identical checkout requests arrive concurrently
    Then one request creates the order and the other returns the same order
    And exactly one order is persisted for the request
    And the database contains these exact order items:
      | sku | quantity | unit_cents |
      | MUG | 2        | 129900     |
    When the same request ID is reused with "MUG" quantity 1
    Then the API returns HTTP 409
    And the API returns error "IDEMPOTENCY_CONFLICT"
    And exactly one order is persisted for the request
