CREATE UNIQUE INDEX uk_active_appointment_time
ON appointments (appointment_time)
WHERE status = 'SCHEDULED';
