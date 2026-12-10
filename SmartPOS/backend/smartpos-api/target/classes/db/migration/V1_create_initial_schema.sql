CREATE TABLE schema_verification (
                                     id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                                     message VARCHAR(255) NOT NULL,
                                     created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

INSERT INTO schema_verification (message)
VALUES ('SmartPOS AI database initialized successfully');
