WITH ranked_notifications AS (
    SELECT id,
           ROW_NUMBER() OVER (
               PARTITION BY user_id
               ORDER BY created_at DESC, id DESC
           ) AS position
    FROM notifications
)
DELETE FROM notifications
WHERE id IN (
    SELECT id
    FROM ranked_notifications
    WHERE position > 10
);
