# dbbackup — Database Backup & Restore CLI Utility

A production-grade, cross-platform command-line tool for backing up, compressing, encrypting, storing, and restoring databases across multiple DBMS.

![Java 17+](https://img.shields.io/badge/Java-17%2B-blue)
[![CI](https://github.com/vaibhav9039/DatabaseBackupUtility/actions/workflows/ci.yml/badge.svg)](https://github.com/vaibhav9039/DatabaseBackupUtility/actions/workflows/ci.yml)
![License](https://img.shields.io/badge/license-MIT-green)

---

## Architecture

```
CLI (Picocli) ─▶ BackupOrchestrator / RestoreOrchestrator
                    ├── DatabaseConnector (MySQL | PostgreSQL | MongoDB | SQLite)
                    ├── CompressionEngine (GZIP | ZIP)
                    ├── EncryptionEngine  (AES-256-GCM + PBKDF2)
                    ├── StorageProvider   (Local | AWS S3 / MinIO)
                    ├── BackupLogger & BackupHistoryManager (JSON + FileLock)
                    └── NotificationService (Slack Webhooks)
```

---

## Features

| Feature | Details |
|---------|---------|
| **Multi-DBMS Support** | MySQL, PostgreSQL, MongoDB, SQLite |
| **Backup Types** | Full, Incremental, Differential |
| **Compression** | GZIP, ZIP |
| **Encryption** | AES-256-GCM with PBKDF2 key derivation |
| **Local Storage** | Organized directory structure with retention policies |
| **Cloud Storage** | AWS S3 (with S3-compatible services support) |
| **Scheduling** | Cron-based automated backups |
| **Notifications** | Slack webhook integration |
| **Restore** | Full and selective table/collection restore |
| **Logging** | Structured logging with rolling file appenders |
| **History** | Searchable backup history with metadata tracking |
| **Security** | Password masking, env var support, no CLI password exposure |

---

## Quick Start

### Prerequisites

- **Java 17+** (JDK)
- Database CLI tools installed for your DBMS:
  - MySQL: `mysqldump`, `mysql`
  - PostgreSQL: `pg_dump`, `pg_restore`
  - MongoDB: `mongodump`, `mongorestore`
  - SQLite: No external tools needed

### Build from Source

```bash
# Clone the repository
git clone https://github.com/vaibhav9039/DatabaseBackupUtility.git
cd DatabaseBackupUtility

# Run tests and build the fat JAR
./gradlew test shadowJar

# The executable JAR is at: build/libs/dbbackup.jar
```

### Download Pre-built Release

Download `dbbackup.jar` and its `.sha256` checksum from the [GitHub Releases](https://github.com/vaibhav9039/DatabaseBackupUtility/releases) page, or pull the container image:

```bash
docker pull ghcr.io/vaibhav9039/dbbackup:latest
```

### Run with Docker & Local Sandbox (MySQL + PostgreSQL + MinIO S3)

```bash
# Start MySQL, PostgreSQL, and MinIO (local S3)
docker compose up -d

# Run dbbackup inside Docker with native DB clients pre-installed
docker compose run --rm dbbackup test \
  --db-type mysql --host mysql --port 3306 \
  --user root --password rootpassword --database sampledb
```

### Run

```bash
# Show help
java -jar build/libs/dbbackup.jar --help

# Show help for a specific command
java -jar build/libs/dbbackup.jar backup --help
```

---

## Usage Examples

### Test Database Connectivity

```bash
# MySQL
java -jar build/libs/dbbackup.jar test \
  --db-type mysql --host localhost --port 3306 \
  --user root --password secret --database mydb

# PostgreSQL
java -jar build/libs/dbbackup.jar test \
  --db-type postgresql --host localhost \
  --user admin --password secret --database analytics

# SQLite
java -jar build/libs/dbbackup.jar test \
  --db-type sqlite --db-path /path/to/database.db
```

### Backup

```bash
# Full MySQL backup with GZIP compression (local storage)
java -jar build/libs/dbbackup.jar backup \
  --db-type mysql --host localhost --user root --password secret \
  --database mydb --type full --compress gzip --output ./backups

# PostgreSQL backup of specific tables to AWS S3
java -jar build/libs/dbbackup.jar backup \
  --db-type postgresql --host db.example.com --user admin --password secret \
  --database analytics --tables users,orders \
  --compress gzip --storage s3 --s3-bucket my-backups --s3-region us-east-1

# Encrypted backup with Slack notification
java -jar build/libs/dbbackup.jar backup \
  --db-type mysql --host localhost --user root --password secret \
  --database mydb --compress gzip --encrypt --encrypt-passphrase "MySecretKey123!" \
  --notify-slack "https://hooks.slack.com/services/XXX/YYY/ZZZ"

# SQLite backup
java -jar build/libs/dbbackup.jar backup \
  --db-type sqlite --db-path /data/app.db --type full --compress gzip

# Using a config file
java -jar build/libs/dbbackup.jar backup --config config/dbbackup.yaml
```

### Restore

```bash
# Restore from a local backup
java -jar build/libs/dbbackup.jar restore \
  --db-type mysql --host localhost --user root --password secret \
  --database mydb --source ./backups/mysql_mydb_full_2026-08-13_02-00-00.sql.gz

# Selective table restore (PostgreSQL)
java -jar build/libs/dbbackup.jar restore \
  --db-type postgresql --host localhost --user admin --password secret \
  --database analytics --source ./backups/analytics.dump --tables users

# Restore an encrypted backup
java -jar build/libs/dbbackup.jar restore \
  --db-type mysql --host localhost --user root --password secret \
  --database mydb --source ./backups/backup.sql.gz.enc \
  --decrypt --decrypt-passphrase "MySecretKey123!"
```

### Schedule Automated Backups

```bash
# Schedule daily backups at 2 AM using a config file
java -jar build/libs/dbbackup.jar schedule \
  --cron "0 2 * * *" --config config/dbbackup.yaml

# Schedule and run immediately first
java -jar build/libs/dbbackup.jar schedule \
  --cron "0 2 * * *" --config config/dbbackup.yaml --run-now
```

### View Backup History

```bash
# Show last 10 backups
java -jar build/libs/dbbackup.jar history

# Show last 20 backups
java -jar build/libs/dbbackup.jar history --last 20
```

---

## Configuration

The tool supports configuration via:
1. **CLI arguments** (highest priority)
2. **YAML config file** (via `--config` flag)
3. **Environment variables** (referenced in YAML with `${VAR_NAME}` syntax)

See [`config/dbbackup.yaml`](config/dbbackup.yaml) for a fully documented sample configuration.

### Environment Variables

| Variable | Description |
|----------|-------------|
| `DB_HOST` | Database host |
| `DB_USER` | Database username |
| `DB_PASSWORD` | Database password |
| `DB_NAME` | Database name |
| `S3_BUCKET` | AWS S3 bucket name |
| `AWS_REGION` | AWS region |
| `AWS_ACCESS_KEY_ID` | AWS access key |
| `AWS_SECRET_ACCESS_KEY` | AWS secret key |
| `BACKUP_ENCRYPTION_PASSPHRASE` | Encryption passphrase |
| `SLACK_WEBHOOK_URL` | Slack incoming webhook URL |

---

## Project Structure

```
DatabaseBackUpUtility/
├── build.gradle                    # Gradle build configuration
├── config/
│   └── dbbackup.yaml              # Sample configuration
├── src/main/java/com/dbbackup/
│   ├── cli/                       # Picocli CLI commands
│   │   ├── MainCommand.java       # Root command & entry point
│   │   ├── BackupCommand.java     # backup subcommand
│   │   ├── RestoreCommand.java    # restore subcommand
│   │   ├── TestCommand.java       # test subcommand
│   │   ├── ScheduleCommand.java   # schedule subcommand
│   │   └── HistoryCommand.java    # history subcommand
│   ├── config/                    # Configuration loading
│   │   ├── AppConfig.java         # Config POJO
│   │   └── ConfigLoader.java      # YAML loader with env vars
│   ├── core/                      # Core orchestration
│   │   ├── BackupOrchestrator.java
│   │   ├── RestoreOrchestrator.java
│   │   └── BackupMetadata.java
│   ├── db/                        # Database connectors
│   │   ├── DatabaseConnector.java # Strategy interface
│   │   ├── DatabaseConnectorFactory.java
│   │   ├── ConnectionParams.java
│   │   ├── MySQLConnector.java
│   │   ├── PostgreSQLConnector.java
│   │   ├── MongoDBConnector.java
│   │   └── SQLiteConnector.java
│   ├── compress/                  # Compression engines
│   │   ├── CompressionEngine.java
│   │   ├── GzipCompressor.java
│   │   └── ZipCompressor.java
│   ├── encrypt/                   # Encryption engines
│   │   ├── EncryptionEngine.java
│   │   └── AesEncryptor.java
│   ├── storage/                   # Storage providers
│   │   ├── StorageProvider.java
│   │   ├── StorageProviderFactory.java
│   │   ├── LocalStorageProvider.java
│   │   └── S3StorageProvider.java
│   ├── logging/                   # Logging & history
│   │   ├── BackupLogger.java
│   │   └── BackupHistoryManager.java
│   ├── notify/                    # Notifications
│   │   ├── NotificationService.java
│   │   └── SlackNotifier.java
│   ├── schedule/                  # Scheduling
│   │   ├── BackupScheduler.java
│   │   └── BackupJob.java
│   └── util/                      # Utilities
│       ├── ProcessRunner.java
│       ├── FileUtils.java
│       └── PasswordMasker.java
└── src/main/resources/
    └── logback.xml                # Logging configuration
```

---

## Supported Databases

| DBMS | Backup Tool | Backup Types | Selective Backup | Default Port |
|------|------------|-------------|-----------------|-------------|
| MySQL | `mysqldump` | Full, Incremental | ✅ Tables | 3306 |
| PostgreSQL | `pg_dump` | Full | ✅ Tables | 5432 |
| MongoDB | `mongodump` | Full | ✅ Collections | 27017 |
| SQLite | JDBC VACUUM | Full | ❌ | N/A |

---

## Security

- **Passwords** are never passed via command-line arguments to external processes (uses environment variables like `MYSQL_PWD`, `PGPASSWORD`)
- **Password masking** in all log output
- **AES-256-GCM** encryption with PBKDF2 key derivation (65,536 iterations)
- **Environment variable** support in config files to avoid storing secrets in plaintext
- **SHA-256 checksums** for backup integrity verification

---

## License

MIT License — see [LICENSE](LICENSE) for details.
