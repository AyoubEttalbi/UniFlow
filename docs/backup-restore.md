# Backup and restore

UniFlow stores state in two Compose volumes:

- `pgdata` — PostgreSQL database, including Flyway history and audit logs.
- `uploads` — PDF materials, task submissions and attachments written through `StorageService`.

`docker compose down` keeps both volumes. `docker compose down -v` deletes them and is destructive.

## Backup

```bash
bash scripts/backup.sh
```

The script reads `.env`, dumps the database with `pg_dump -Fc`, archives `uniflow_uploads`, and writes both files to `backups/<UTC timestamp>/`.

## Restore

Stop the API first so no writes race the restore:

```bash
bash scripts/restore.sh "$PWD/backups/<timestamp>"
```

The script stops `backend`, runs `pg_restore --clean --if-exists --no-owner`, replaces the `uploads` volume contents, and restarts `backend`. Verify with:

```bash
curl http://127.0.0.1:8090/api/v1/ping
```

## Manual commands

```bash
docker compose exec -T db pg_dump -U uniflow -Fc uniflow > database.dump
docker run --rm -v uniflow_uploads:/data -v "$PWD":/backup alpine:3.20 tar czf /backup/uploads.tar.gz -C /data .
```

```bash
docker compose stop backend
docker compose exec -T db pg_restore -U uniflow -d uniflow --clean --if-exists --no-owner < database.dump
docker run --rm -v uniflow_uploads:/data -v "$PWD":/backup alpine:3.20 sh -c 'find /data -mindepth 1 -delete && tar xzf /backup/uploads.tar.gz -C /data'
docker compose start backend
```

## Password changes

Changing `POSTGRES_PASSWORD` or `DB_PASSWORD` does not update an existing PostgreSQL role. Either recreate the volume with `docker compose down -v` and restore a backup, or run `ALTER ROLE uniflow WITH PASSWORD '...'` inside the `db` container and then `docker compose up -d --force-recreate backend`. `docker compose restart` does not re-read `.env`.
