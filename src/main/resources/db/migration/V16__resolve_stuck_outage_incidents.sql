-- Incidents could stay open while the server was already reporting online again (the heartbeat path only
-- resolved on a locally observed OFFLINE -> ONLINE transition). Close them at the last heartbeat.
UPDATE incidents i
SET resolved_at = s.last_heartbeat
FROM servers s
WHERE s.id = i.server_id
  AND i.resolved_at IS NULL
  AND s.status = 0
  AND s.last_heartbeat > i.started_at;
