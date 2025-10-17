CREATE NAMESPACE IF NOT EXISTS "inventory";

CREATE TABLE IF NOT EXISTS inventory.product (
  id INT,
  product_name TEXT,
  stock INT,
  PRIMARY KEY ((id))
);