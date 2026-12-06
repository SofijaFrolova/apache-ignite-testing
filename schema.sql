CREATE ZONE IF NOT EXISTS banking_zone
    (PARTITIONS 10, REPLICAS 3)
    STORAGE PROFILES['default'];

CREATE TABLE IF NOT EXISTS accounts (
        id INT PRIMARY KEY,
        balance DECIMAL(15, 2)
    ) ZONE banking_zone;