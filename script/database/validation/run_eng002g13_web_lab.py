#!/usr/bin/env python3
"""Create an isolated Web lab with the existing G13 infrastructure and RuoYi login."""
import argparse
import hashlib
import json
import os
import re
import secrets
import socket
import subprocess
import urllib.error
import urllib.request
from pathlib import Path

import bcrypt

from run_eng002g13_lab import DOCKER, HISTORY, RABBIT_IMAGE, Lab, call

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[2]
REDIS_IMAGE = "redis@sha256:7f7d30b7fdd09467bac58198a1f166dd69789d348d4fe859cccb20e0cf287fbe"
BASE_SQL_DIGEST = "05af6ccb6ffe4e2f741655bb12780e28ef5f101ffa0ba2eebe255cfe23380ad6"
USERS = range(13401, 13408)
QUARTZ_DIGEST = "4d2753e7d5ad9c6bab343531cca372598fe09b860bc526e978a4d500636ee244"
QUARTZ_SCHEDULER = "eng002g13WebScheduler"


SANITATION_ROLES = {
    "sanitation_terminal": "SELECT,UPDATE",
    "sanitation_source_grant": "SELECT,UPDATE",
    "sanitation_ingest_event": "SELECT,INSERT",
    "sanitation_ingest_outbox": "SELECT,INSERT,UPDATE",
    "sanitation_weighing_record": "SELECT,INSERT",
    "sanitation_weighing_detail": "SELECT,INSERT",
    "sanitation_business_inbox": "SELECT,INSERT,UPDATE",
    "sanitation_business_outbox": "SELECT,INSERT",
}


def snapshot(lab, names):
    identifiers = [f"`{name}`" for name in sorted(names)]
    ddl = lab.sql(";".join(f"SHOW CREATE TABLE {name}" for name in identifiers))
    checksums = lab.sql("CHECKSUM TABLE " + ",".join(identifiers) + " EXTENDED")
    if len(checksums.splitlines()) != len(names) or any(line.endswith("\tNULL") for line in checksums.splitlines()):
        raise RuntimeError("Could not verify all table data checksums")
    return {"tables": sorted(names), "ddl_sha256": hashlib.sha256(ddl.encode()).hexdigest(),
            "data_checksums": checksums.splitlines()}


def history(lab):
    return [line.split("\t") for line in lab.sql(
        f"SELECT installed_rank,version,type,script,checksum,success FROM {HISTORY} ORDER BY installed_rank").splitlines()]


def migrate_web(lab, flyway_classpath, java):
    sql = (ROOT / "sql/mysql/ruoyi-vue-pro.sql").read_bytes()
    if hashlib.sha256(sql).hexdigest() != BASE_SQL_DIGEST:
        raise RuntimeError("Base RuoYi SQL digest does not match approved source")
    text = sql.decode("utf-8")
    names = set(re.findall(r"(?im)^(?:DROP TABLE IF EXISTS|CREATE TABLE|INSERT INTO|ALTER TABLE)\s+`([^\x60]+)`", text))
    demo_tables = {"yudao_demo01_contact", "yudao_demo02_category", "yudao_demo03_course",
                   "yudao_demo03_grade", "yudao_demo03_student"}
    if len(names) != 48 or any(not name.startswith(("infra_", "system_")) and name not in demo_tables for name in names):
        raise RuntimeError("Base SQL touches an unexpected schema scope")
    if re.search(r"(?im)^\s*(USE\s|GRANT\s|CREATE\s+(USER|DATABASE)|DROP\s+DATABASE|SET\s+GLOBAL)", text):
        raise RuntimeError("Base SQL includes an out-of-scope operation")
    sql_blob = hashlib.sha1(f"blob {len(sql)}\0".encode() + sql).hexdigest()
    lab.check_database(empty=True)
    print(json.dumps({"sql": "sql/mysql/ruoyi-vue-pro.sql", "bytes": len(sql), "git_blob": sql_blob,
                      "sha256": BASE_SQL_DIGEST, "tables": sorted(names)}), flush=True)
    lab.sql(f"CREATE USER 'lab_migrate'@'%' IDENTIFIED BY '{lab.secret['migrator']}' REQUIRE SSL;"
            f"CREATE USER 'lab_run'@'%' IDENTIFIED BY '{lab.secret['runtime']}' REQUIRE SSL;"
            "GRANT SELECT,INSERT,CREATE,REFERENCES,INDEX,ALTER ON `sanitation\\_lab`.* TO 'lab_migrate'@'%';"
            f"GRANT CREATE,UPDATE ON `sanitation_lab`.`{HISTORY}` TO 'lab_migrate'@'%'")
    print(lab.sql("SHOW GRANTS FOR 'lab_migrate'@'%'"), flush=True)
    account = call(DOCKER + ["exec", "-i", lab.mysql, "sh", "-c",
        'IFS= read -r MYSQL_PWD; export MYSQL_PWD; exec mysql -NB --ssl-mode=REQUIRED --protocol=TCP -h127.0.0.1 -ulab_migrate sanitation_lab'],
        stdin=lab.secret["migrator"] + "\nSELECT CURRENT_USER(),DATABASE(),@@server_uuid,@@session.time_zone;\nSHOW SESSION STATUS LIKE 'Ssl_cipher';\n")
    rows = account.splitlines()
    if rows[0].split("\t") != ["lab_migrate@%", "sanitation_lab", lab.uuid, "+00:00"] or not rows[1].split("\t")[-1]:
        raise RuntimeError("Unverified migration identity or TLS")
    print(account, flush=True)
    lab.sql(text)
    if set(lab.sql("SHOW TABLES").splitlines()) != names or not {"system_users", "system_role", "infra_config"} <= names:
        raise RuntimeError("Imported RuoYi catalog differs from the fixed SQL scope")
    original = snapshot(lab, names)
    (lab.work / "ruoyi-before.json").write_text(json.dumps(original, indent=2))

    def migrate(action, expected, name):
        print(f"Runner {action} weighing db/migration", flush=True)
        output = lab.run_migration(action, flyway_classpath, java)
        (lab.work / name).write_text(output + "\n")
        print(output, flush=True)
        if expected not in output:
            raise RuntimeError("Runner result did not match the expected migration phase")

    migrate("baseline", "explicitly baselined at 0", "baseline.log")
    initial = history(lab)
    if len(initial) != 1 or initial[0][:3] != ["1", "0", "BASELINE"] or initial[0][-1] != "1":
        raise RuntimeError("Invalid baseline history")
    if set(lab.sql("SHOW TABLES").splitlines()) != names | {HISTORY}:
        raise RuntimeError("Baseline must not create sanitation tables")
    migrate("validate", "validated", "validate-before.log")
    migrate("migrate", "applied=3", "migrate-first.log")
    migrate("validate", "validated", "validate-after.log")
    migrated = history(lab)
    applied = ["V0001__sanitation_device.sql", "V0002__sanitation_ingest.sql", "V0003__sanitation_weighing.sql"]
    if migrated[:1] != initial or len(migrated) != 4:
        raise RuntimeError("Expected baseline and three successful migrations")
    for rank, row in enumerate(migrated[1:], 1):
        if row[:4] != [str(rank + 1), f"{rank:04}", "SQL", applied[rank - 1]] or row[-1] != "1" or not re.fullmatch(r"-?[0-9]+", row[-2]):
            raise RuntimeError("Unexpected applied migration identity or checksum")
    expected = names | set(SANITATION_ROLES) | {HISTORY}
    if set(lab.sql("SHOW TABLES").splitlines()) != expected:
        raise RuntimeError("Unexpected migrated catalog")
    sanitation_ddl = lab.sql(";".join(f"SHOW CREATE TABLE `{name}`" for name in sorted(SANITATION_ROLES)))
    if sanitation_ddl.count("ENGINE=InnoDB") != len(SANITATION_ROLES):
        raise RuntimeError("Expected eight InnoDB sanitation tables")
    migrate("migrate", "applied=0", "migrate-repeat.log")
    if history(lab) != migrated or sanitation_ddl != lab.sql(";".join(f"SHOW CREATE TABLE `{name}`" for name in sorted(SANITATION_ROLES))):
        raise RuntimeError("Repeated migration changed history or sanitation structure")
    if set(lab.sql("SHOW TABLES").splitlines()) != expected:
        raise RuntimeError("Repeated migration changed the table catalog")
    final = snapshot(lab, names)
    (lab.work / "ruoyi-after.json").write_text(json.dumps(final, indent=2))
    if original != final:
        raise RuntimeError("Migration changed RuoYi structure or data")
    lab.verify_schema()
    (lab.work / "sanitation-ddl.tsv").write_text(sanitation_ddl + "\n")
    (lab.work / "flyway-history.json").write_text(json.dumps(migrated, indent=2) + "\n")
    (lab.work / "final-tables.json").write_text(json.dumps(sorted(expected), indent=2) + "\n")
    (lab.work / "recovery-ready.json").write_text(json.dumps({"base_tables": sorted(names), "history": migrated}, indent=2))


def provision(lab, names):
    lab.check_database()
    lab.sql(";".join(f"GRANT {privileges} ON sanitation_lab.`{table}` TO 'lab_run'@'%'"
                     for table, privileges in SANITATION_ROLES.items()))
    backend_fixture = (HERE / "eng002g13-security-fixtures.sql").read_text()
    for label in ("a", "b"):
        digest = hashlib.sha256(bytes.fromhex(lab.secret["token_" + label])).hexdigest()
        backend_fixture = backend_fixture.replace("@TOKEN_" + label.upper() + "_SHA256@", digest)
    lab.sql(backend_fixture)
    users = {str(user): secrets.token_hex(8) for user in USERS}
    fixture = (HERE / "eng002g13-web-fixtures.sql").read_text()
    for user, value in users.items():
        fixture = fixture.replace(f"@HASH_{user}@", bcrypt.hashpw(value.encode(), bcrypt.gensalt()).decode())
    lab.sql(fixture)
    database_password = secrets.token_hex(24)
    lab.sql(f"CREATE USER 'lab_web_run'@'%' IDENTIFIED BY '{database_password}' REQUIRE SSL")
    roles = {
        "sanitation_terminal": "SELECT,UPDATE",
        "sanitation_source_grant": "SELECT,UPDATE",
        "sanitation_ingest_event": "SELECT,INSERT",
        "sanitation_ingest_outbox": "SELECT,INSERT,UPDATE",
        "sanitation_weighing_record": "SELECT,INSERT",
        "sanitation_weighing_detail": "SELECT,INSERT",
        "sanitation_business_inbox": "SELECT,INSERT,UPDATE",
        "sanitation_business_outbox": "SELECT,INSERT",
        "system_users": "SELECT,UPDATE",
        "system_login_log": "SELECT,INSERT",
        "system_oauth2_access_token": "SELECT,INSERT,UPDATE (update_time,updater,deleted)",
        "system_oauth2_refresh_token": "SELECT,INSERT,UPDATE (update_time,updater,deleted)",
        "infra_api_access_log": "INSERT",
        "infra_api_error_log": "INSERT",
    }
    for table in sorted(name for name in names if name.startswith(("infra_", "system_"))):
        roles.setdefault(table, "SELECT")
    lab.sql(";".join(f"GRANT {privileges} ON sanitation_lab.`{table}` TO 'lab_web_run'@'%'" for table, privileges in roles.items()))
    print(lab.sql("SHOW GRANTS FOR 'lab_web_run'@'%'"), flush=True)
    return users, database_password


def configure_relay_scheduler(lab):
    lab.check_database()
    sql = (ROOT / "sql/mysql/quartz.sql").read_bytes()
    if hashlib.sha256(sql).hexdigest() != QUARTZ_DIGEST:
        raise RuntimeError("Quartz SQL digest mismatch")
    text = sql.decode("utf-8")
    pattern = r"(?im)^(?:DROP TABLE IF EXISTS|CREATE TABLE|INSERT INTO)\s+`(QRTZ_[A-Z_]+)`"
    tables = set(re.findall(pattern, text))
    if len(tables) != 11:
        raise RuntimeError("Unexpected Quartz object list")
    objects = set(lab.sql("SHOW TABLES").splitlines())
    existing = objects & tables
    if not existing:
        lab.sql(text)
    elif existing != tables:
        raise RuntimeError("Partial Quartz catalog; preserve the isolated instance")
    if tables - set(lab.sql("SHOW TABLES").splitlines()):
        raise RuntimeError("Quartz catalog does not match the fixed SQL")
    if lab.sql(f"SELECT JOB_NAME FROM QRTZ_JOB_DETAILS WHERE SCHED_NAME='{QUARTZ_SCHEDULER}'"
               " AND JOB_NAME <> 'ingestOutboxRelayJob'"):
        raise RuntimeError("Unexpected job in the isolated scheduler")
    grants = [f"GRANT SELECT,INSERT,UPDATE,DELETE ON sanitation_lab.`{table}` TO 'lab_web_run'@'%';"
              for table in sorted(tables)]
    grants.extend(f"GRANT SELECT,INSERT,UPDATE ON sanitation_lab.`{table}` TO 'lab_web_run'@'%';"
                  for table in ("infra_job", "infra_job_log"))
    lab.sql("".join(grants))
    print(json.dumps({"scheduler": QUARTZ_SCHEDULER, "quartz_sha256": QUARTZ_DIGEST,
                      "quartz_bytes": len(sql), "quartz_tables": sorted(tables)}), flush=True)


def register_relay_job(lab, port):
    lab.check_database()
    bean = "ingestOutboxRelayJob"
    jobs = lab.sql(f"SELECT JOB_NAME FROM QRTZ_JOB_DETAILS WHERE SCHED_NAME='{QUARTZ_SCHEDULER}'")
    if jobs == bean:
        print("Isolated relay job already registered", flush=True)
        return
    if jobs or lab.sql(f"SELECT id FROM infra_job WHERE handler_name='{bean}' AND deleted=0"):
        raise RuntimeError("Conflicting relay job registration")
    if lab.sql("SELECT username FROM system_users WHERE id=1 AND tenant_id=1 AND status=0 AND deleted=0") != "admin":
        raise RuntimeError("Fixed isolated setup identity was not found")
    password = secrets.token_hex(8)
    password_hash = bcrypt.hashpw(password.encode(), bcrypt.gensalt()).decode()
    lab.sql(f"UPDATE system_users SET password='{password_hash}' WHERE id=1 AND tenant_id=1 AND username='admin'")
    opener = urllib.request.build_opener(urllib.request.ProxyHandler({}), LocalOnly())
    base = f"http://127.0.0.1:{port}/admin-api"

    def post(endpoint, payload=None, access_token=None):
        headers = {"tenant-id": "1", "Content-Type": "application/json"}
        if access_token:
            headers["Authorization"] = "Bearer " + access_token
        body = json.dumps(payload).encode() if payload is not None else None
        request = urllib.request.Request(base + endpoint, data=body, headers=headers, method="POST")
        with opener.open(request, timeout=15) as response:
            result = json.load(response)
        if result.get("code") != 0:
            raise RuntimeError(f"Isolated relay setup {endpoint} returned code {result.get('code')}")
        return result.get("data")

    token = None
    try:
        login = post("/system/auth/login", {"username": "admin", "password": password})
        if int(login["userId"]) != 1:
            raise RuntimeError("Unexpected isolated setup identity")
        token = login["accessToken"]
        job_id = post("/infra/job/create", {"name": "ENG002G13 isolated ingest relay", "handlerName": bean,
                      "cronExpression": "0/5 * * * * ?", "handlerParam": "",
                      "retryCount": 0, "retryInterval": 0, "monitorTimeout": 0}, token)
        if lab.sql(f"SELECT JOB_NAME FROM QRTZ_JOB_DETAILS WHERE SCHED_NAME='{QUARTZ_SCHEDULER}'") != bean:
            raise RuntimeError("Relay job was not registered in the isolated scheduler")
        print(json.dumps({"isolated_relay_job": job_id, "handler": bean, "scheduler": QUARTZ_SCHEDULER}))
    finally:
        if token:
            post("/system/auth/logout", access_token=token)


class LocalOnly(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, request, fp, code, message, headers, newurl):
        return None


def start_redis(lab, password):
    config = lab.work / "redis.conf"
    config.write_text(f"bind 0.0.0.0\nprotected-mode yes\nrequirepass {password}\nsave \"\"\n")
    config.chmod(0o644)  # The containing lab directory is 0700, and Redis reads this as its own UID.
    compose = DOCKER + ["compose", "-f", str(HERE / "eng002g13-web-compose.yaml"), "-p", lab.project]
    env = os.environ | {"ENG13_WEB_REDIS_CONFIG": str(config)}
    call(compose + ["up", "-d", "--pull", "never", "redis"], env=env)
    redis = call(compose + ["ps", "-q", "redis"], env=env)
    labels = call(DOCKER + ["inspect", "-f", '{{index .Config.Labels "org.weeleng.eng002g13"}} {{.Config.Image}}', redis])
    ports = json.loads(call(DOCKER + ["inspect", "-f", "{{json .NetworkSettings.Ports}}", redis]))
    if labels != "web-isolated " + REDIS_IMAGE or set(ports) != {"6379/tcp"}:
        raise RuntimeError("Redis lab identity failure")
    mapping, = ports["6379/tcp"]
    port = int(mapping["HostPort"])
    if mapping["HostIp"] != "127.0.0.1" or port <= 1024 or port == 6379:
        raise RuntimeError("Redis lab port failure")
    return redis, port


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--work", required=True, type=Path)
    parser.add_argument("--flyway-classpath")
    parser.add_argument("--existing", action="store_true")
    parser.add_argument("--server-jar", type=Path)
    parser.add_argument("--prepare-only", action="store_true")
    parser.add_argument("--recovery-only", action="store_true")
    parser.add_argument("--configure-recovered", action="store_true")
    parser.add_argument("--register-relay", action="store_true")
    args = parser.parse_args()
    if sum((args.prepare_only, args.recovery_only, args.configure_recovered, args.existing, args.register_relay)) > 1:
        parser.error("select one lab mode")
    if not (args.prepare_only or args.recovery_only or args.configure_recovered or args.register_relay) and (not args.server_jar or not args.server_jar.is_file()):
        parser.error("a built JDK17 server jar is required")
    os.umask(0o077)
    work = args.work.resolve()
    if args.existing or args.configure_recovered or args.register_relay:
        if work.stat().st_mode & 0o077:
            parser.error("existing lab must be a private directory")
        identity = json.loads((work / "identity.json").read_text())
        lab = Lab.__new__(Lab)
        lab.work = work
        lab.project = identity["project"]
        lab.secret = json.loads((work / "secrets.json").read_text())
        lab.mysql, lab.port, lab.uuid = identity["container"], identity["db_port"], identity["uuid"]
        lab.rabbit, lab.rabbit_port = identity["rabbit_container"], identity["rabbit_port"]
        lab.check_database()
        if lab.check_socket(lab.rabbit, "5672/tcp", RABBIT_IMAGE) != lab.rabbit_port:
            raise RuntimeError("Prepared RabbitMQ port changed")
    else:
        if not args.flyway_classpath:
            parser.error("a verified Flyway classpath is required")
        lab = Lab(work)
        migrate_web(lab, args.flyway_classpath, "java")
        if args.recovery_only:
            return
        identity = json.loads((lab.work / "identity.json").read_text())
    if args.register_relay:
        port = identity["server_port"]
        if not 1024 < port < 65536:
            raise RuntimeError("Prepared Web Server port is invalid")
        register_relay_job(lab, port)
        return
    if args.existing:
        web_secret = json.loads((work / "web-secrets.json").read_text())
        redis, redis_port, port = identity["redis_container"], identity["redis_port"], identity["server_port"]
        database_password, redis_password = web_secret["database"], web_secret["redis"]
    else:
        ready = json.loads((work / "recovery-ready.json").read_text())
        if history(lab) != ready["history"]:
            raise RuntimeError("Recovered history changed before account initialization")
        users, database_password = provision(lab, set(ready["base_tables"]))
        redis_password = secrets.token_hex(24)
        redis, redis_port = start_redis(lab, redis_password)
        with socket.socket() as listener:
            listener.bind(("127.0.0.1", 0))
            port = listener.getsockname()[1]
        identity.update(server_port=port, redis_container=redis, redis_port=redis_port)
        (lab.work / "identity.json").write_text(json.dumps(identity, indent=2))
        (lab.work / "web-secrets.json").write_text(json.dumps({"users": users, "database": database_password, "redis": redis_password}))
        if args.prepare_only or args.configure_recovered:
            return
    lab.check_database()
    label = call(DOCKER + ["inspect", "-f", '{{index .Config.Labels "org.weeleng.eng002g13"}} {{.Config.Image}}', redis])
    current = json.loads(call(DOCKER + ["inspect", "-f", "{{json .NetworkSettings.Ports}}", redis]))
    if label != "web-isolated " + REDIS_IMAGE or current != {"6379/tcp": [{"HostIp": "127.0.0.1", "HostPort": str(redis_port)}]}:
        raise RuntimeError("Prepared Redis identity changed")
    if not 1024 < port < 65536:
        raise RuntimeError("Prepared Web Server port is invalid")
    jdbc = f"jdbc:mysql://127.0.0.1:{lab.port}/sanitation_lab?sslMode=REQUIRED&connectionTimeZone=UTC"
    env = os.environ | {
        "SPRING_DATASOURCE_DYNAMIC_DATASOURCE_MASTER_URL": jdbc,
        "SPRING_DATASOURCE_DYNAMIC_DATASOURCE_SLAVE_URL": jdbc,
        "SPRING_DATASOURCE_DYNAMIC_DATASOURCE_MASTER_USERNAME": "lab_web_run",
        "SPRING_DATASOURCE_DYNAMIC_DATASOURCE_SLAVE_USERNAME": "lab_web_run",
        "SPRING_DATASOURCE_DYNAMIC_DATASOURCE_MASTER_PASSWORD": database_password,
        "SPRING_DATASOURCE_DYNAMIC_DATASOURCE_SLAVE_PASSWORD": database_password,
        "SPRING_DATA_REDIS_HOST": "127.0.0.1",
        "SPRING_DATA_REDIS_PORT": str(redis_port),
        "SPRING_DATA_REDIS_PASSWORD": redis_password,
        "SPRING_RABBITMQ_HOST": "127.0.0.1",
        "SPRING_RABBITMQ_PORT": str(lab.rabbit_port),
        "SPRING_RABBITMQ_USERNAME": "eng013_lab",
        "SPRING_RABBITMQ_PASSWORD": lab.secret["ENG13_RABBIT_PASSWORD"],
        "ENG002G13_MOBA_TEST_ENABLED": "true",
        "ENG002G13_RELAY_ENABLED": "true",
    }
    configure_relay_scheduler(lab)
    launch = ["java", "-jar", str(args.server_jar.resolve()), "--spring.profiles.active=local,sanitation-test",
              "--server.address=127.0.0.1", f"--server.port={port}", "--yudao.security.mock-enable=false",
              "--spring.boot.admin.client.enabled=false", "--spring.datasource.druid.stat-view-servlet.enabled=false",
              "--spring.sql.init.mode=never", "--flowable.database-schema-update=false",
              "--spring.autoconfigure.exclude="
              "org.springframework.ai.vectorstore.qdrant.autoconfigure.QdrantVectorStoreAutoConfiguration,"
              "org.springframework.ai.vectorstore.milvus.autoconfigure.MilvusVectorStoreAutoConfiguration",
              f"--spring.quartz.scheduler-name={QUARTZ_SCHEDULER}",
              f"--spring.quartz.properties.org.quartz.scheduler.instanceName={QUARTZ_SCHEDULER}",
              "--spring.quartz.jdbc.initialize-schema=never",
              f"--logging.file.name={lab.work / 'spring.log'}"]
    with (lab.work / "server.stdout.log").open("w") as output:
        subprocess.run(launch, env=env, stdout=output, stderr=subprocess.STDOUT, check=True)


if __name__ == "__main__":
    main()
