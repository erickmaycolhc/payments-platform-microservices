ALTER TABLE customer ADD COLUMN owner_id VARCHAR(100); -- save sub the keycloak

CREATE UNIQUE INDEX uq_customer_owner_id ON customer(owner_id);