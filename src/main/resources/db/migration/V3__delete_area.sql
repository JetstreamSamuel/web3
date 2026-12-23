CREATE INDEX check_result_version ON check_result (version_id);

CREATE OR REPLACE FUNCTION reject_area_version_change() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    IF TG_OP = 'UPDATE' THEN
        RAISE EXCEPTION 'A published area version cannot be updated';
END IF;

    IF OLD.id = (SELECT max(id) FROM area_version) THEN
        RAISE EXCEPTION 'The current area version cannot be deleted';
END IF;

RETURN OLD;
END;
$$;