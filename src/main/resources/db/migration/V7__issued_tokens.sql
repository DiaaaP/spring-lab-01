CREATE TABLE issued_token (
    token_id VARCHAR(36) PRIMARY KEY,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL
);
CREATE INDEX idx_issued_token_expiry ON issued_token(expires_at);
