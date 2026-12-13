CREATE TABLE IF NOT EXISTS public.t_audit_log (
    audit_log_id          BIGSERIAL PRIMARY KEY,
    audit_log_idf         UUID         NOT NULL UNIQUE,
    audit_log_user_id     BIGINT,
    audit_log_username    VARCHAR(255),
    audit_log_service_name VARCHAR(255),
    audit_log_action      VARCHAR(255),
    audit_log_entity_name VARCHAR(255),
    audit_log_entity_id   VARCHAR(255),
    audit_log_description TEXT,
    audit_log_ip_address  VARCHAR(255),
    audit_log_user_agent  TEXT,
    audit_log_created_at  TIMESTAMP
);

CREATE TABLE IF NOT EXISTS public.t_audit_log_detail (
    audit_log_detail_id           BIGSERIAL PRIMARY KEY,
    audit_log_detail_idf          UUID NOT NULL UNIQUE,
    audit_log_detail_audit_log_id BIGINT REFERENCES public.t_audit_log (audit_log_id),
    audit_log_detail_field_name   VARCHAR(150),
    audit_log_detail_old_value    TEXT,
    audit_log_detail_new_value    TEXT
);

CREATE INDEX IF NOT EXISTS idx_t_audit_log_created_at ON public.t_audit_log (audit_log_created_at DESC);
CREATE INDEX IF NOT EXISTS idx_t_audit_log_service_name ON public.t_audit_log (audit_log_service_name);
CREATE INDEX IF NOT EXISTS idx_t_audit_log_username ON public.t_audit_log (audit_log_username);
CREATE INDEX IF NOT EXISTS idx_t_audit_log_action ON public.t_audit_log (audit_log_action);
CREATE INDEX IF NOT EXISTS idx_t_audit_log_detail_parent ON public.t_audit_log_detail (audit_log_detail_audit_log_id);
