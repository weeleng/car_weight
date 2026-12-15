#!/usr/bin/env python3
"""Create independently identified ENG-002G-13 MySQL and AMQP test fixtures."""
import argparse
import hashlib
import json
import os
from pathlib import Path
import re
import secrets
import socket
import subprocess
import time

ROOT = Path(__file__).resolve().parents[3]
HERE = Path(__file__).resolve().parent
DOCKER = ["docker", "--host=unix:///var/run/docker.sock"]
MYSQL_IMAGE = "mysql@sha256:32e5836cf9530d670b55a27114f647c7d6bca27efacb87b47f83b41e7362c378"
RABBIT_IMAGE = "rabbitmq@sha256:0b7d3c89232873db9efac8827086e3a886be3a44e5fd44ad6576988458e1925f"
HISTORY = "flyway_sanitation_schema_history"
MARKER = "eng002g13-isolated"


def call(command, *, env=None, stdin=None, expect=0, diagnostic=False):
    result = subprocess.run(command, env=env, input=stdin, text=True, capture_output=True, timeout=150)
    if diagnostic:
        for line in (result.stdout + result.stderr).splitlines():
            if line.startswith(("sanitation_lab ", "Input refused:", "Migration or validation refused:")):
                print(line, flush=True)
    if result.returncode != expect:
        raise RuntimeError(f"{command[0]} {command[1]} exit={result.returncode} expected={expect}")
    return result.stdout.strip()

def configure_dead_letter(broker):
    call(DOCKER + ["exec", broker, "rabbitmqctl", "set_policy", "--apply-to", "quorum_queues",
                   "eng002g13-reliable-dead-letter", r"^sanitation\.eng13\.weighing$",
                   '{"dead-letter-strategy":"at-least-once","overflow":"reject-publish"}'])
    print(call(DOCKER + ["exec", broker, "rabbitmqctl", "-q", "list_policies"]), flush=True)


class Lab:
    def __init__(self, work):
        self.work = work
        work.mkdir(mode=0o700)
        self.project = "eng002g13-" + secrets.token_hex(5)
        self.secret = {key: secrets.token_hex(32) for key in
                       ("ENG13_MYSQL_ROOT", "ENG13_RABBIT_PASSWORD", "migrator", "runtime", "token_a", "token_b")}
        (work / "secrets.json").write_text(json.dumps(self.secret))
        self.compose_env = os.environ | {k: v for k, v in self.secret.items() if k.startswith("ENG13_")}
        self.compose = DOCKER + ["compose", "-f", str(HERE / "eng002g13-compose.yaml"), "-p", self.project]
        call(self.compose + ["up", "-d", "--pull", "never"], env=self.compose_env)
        self.mysql = self.container("mysql")
        self.rabbit = self.container("rabbitmq")
        self.port = self.check_socket(self.mysql, "3306/tcp", MYSQL_IMAGE)
        self.rabbit_port = self.check_socket(self.rabbit, "5672/tcp", RABBIT_IMAGE)
        for _ in range(80):
            try:
                info = self.sql("SELECT @@skip_networking,VERSION(),@@server_uuid,@@report_host,DATABASE(),"
                                "CURRENT_USER(),@@session.time_zone")
                if info.startswith("0\t"):
                    break
            except RuntimeError:
                pass
            time.sleep(2)
        else:
            raise RuntimeError("Isolated MySQL did not start")
        _, version, self.uuid, host, catalog, account, tz = info.split("\t")
        if not version.startswith("8.4.") or (host, catalog, account, tz) != (
                MARKER, "sanitation_lab", "root@localhost", "+00:00"):
            raise RuntimeError("MySQL identity not allowed")
        for _ in range(40):
            try:
                rabbit_version = call(DOCKER + ["exec", self.rabbit, "rabbitmq-diagnostics", "-q", "server_version"])
                break
            except RuntimeError:
                time.sleep(2)
        else:
            raise RuntimeError("Isolated RabbitMQ did not start")
        with socket.create_connection(("127.0.0.1", self.rabbit_port), timeout=3):
            pass
        configure_dead_letter(self.rabbit)
        cat = {"project": self.project, "container": self.mysql, "db_port": self.port, "uuid": self.uuid,
               "mysql_version": version, "rabbit_container": self.rabbit, "rabbit_port": self.rabbit_port,
               "rabbit_version": rabbit_version}
        (work / "identity.json").write_text(json.dumps(cat, indent=2))
        print(json.dumps(cat), flush=True)

    def container(self, service):
        cid = call(self.compose + ["ps", "-q", service], env=self.compose_env)
        if len(cid) != 64:
            raise RuntimeError("Expected one isolated container")
        return cid

    def check_socket(self, cid, port, image):
        owned = call(DOCKER + ["inspect", "-f", '{{index .Config.Labels "org.weeleng.eng002g13"}} {{.Config.Image}}', cid])
        if owned != "isolated " + image:
            raise RuntimeError("Unexpected isolation metadata")
        ports = json.loads(call(DOCKER + ["inspect", "-f", "{{json .NetworkSettings.Ports}}", cid]))
        actual, = ports[port]
        if {k for k, v in ports.items() if v} != {port} or actual["HostIp"] != "127.0.0.1":
            raise RuntimeError("Unexpected host publishing")
        published = int(actual["HostPort"])
        if published in (3306, 5672) or published < 1025:
            raise RuntimeError("Unexpected host port")
        return published

    def check_database(self, empty=False):
        if self.check_socket(self.mysql, "3306/tcp", MYSQL_IMAGE) != self.port:
            raise RuntimeError("Database port changed")
        tag = self.sql("SELECT @@server_uuid,@@report_host,DATABASE(),CURRENT_USER(),@@session.time_zone")
        if tag.split("\t") != [self.uuid, MARKER, "sanitation_lab", "root@localhost", "+00:00"]:
            raise RuntimeError("Database identity changed")
        if empty and self.sql("SHOW TABLES"):
            raise RuntimeError("Expected a new empty catalog")

    def sql(self, query):
        return call(DOCKER + ["exec", "-i", self.mysql, "sh", "-c",
                              'export MYSQL_PWD="$MYSQL_ROOT_PASSWORD"; exec mysql -NB -uroot sanitation_lab'],
                    stdin=query + ";\n")

    def run_migration(self, command, classpath, java):
        self.check_database()
        env = os.environ | {
            "ENG002G13_ENV": MARKER,
            "ENG002G13_UUID": self.uuid,
            "ENG002G13_URL": f"jdbc:mysql://127.0.0.1:{self.port}/sanitation_lab",
            "ENG002G13_HISTORY": HISTORY,
            "ENG002G13_MIGRATOR_PASSWORD": self.secret["migrator"],
        }
        args = [java, "-cp", classpath, "cn.iocoder.sanitation.tools.Runner", command, "weighing", str(ROOT / "db/migration")]
        return call(args, env=env, diagnostic=True)

    def prepare(self, classpath, java):
        self.check_database(empty=True)
        self.sql(f"CREATE USER 'lab_migrate'@'%' IDENTIFIED BY '{self.secret['migrator']}' REQUIRE SSL;"
                 f"CREATE USER 'lab_run'@'%' IDENTIFIED BY '{self.secret['runtime']}' REQUIRE SSL;"
                 "GRANT SELECT,INSERT,CREATE,REFERENCES,INDEX,ALTER ON `sanitation\\_lab`.* TO 'lab_migrate'@'%';"
                 f"GRANT CREATE,UPDATE ON `sanitation_lab`.`{HISTORY}` TO 'lab_migrate'@'%'")
        if "applied=3" not in self.run_migration("migrate", classpath, java):
            raise RuntimeError("Expected exactly three migrations")
        self.run_migration("validate", classpath, java)
        if "applied=0" not in self.run_migration("migrate", classpath, java):
            raise RuntimeError("Repeated migration changed catalog")
        history = self.sql(f"SELECT version,success FROM {HISTORY} ORDER BY installed_rank")
        if history.splitlines() != ["0001\t1", "0002\t1", "0003\t1"]:
            raise RuntimeError("Unexpected migration history")
        print(history, flush=True)
        self.verify_schema()
        self.check_database()
        roles = {
            "sanitation_terminal": "SELECT,UPDATE",
            "sanitation_source_grant": "SELECT,UPDATE",
            "sanitation_ingest_event": "SELECT,INSERT",
            "sanitation_ingest_outbox": "SELECT,INSERT,UPDATE",
            "sanitation_weighing_record": "SELECT,INSERT",
            "sanitation_weighing_detail": "SELECT,INSERT",
            "sanitation_business_inbox": "SELECT,INSERT,UPDATE",
            "sanitation_business_outbox": "SELECT,INSERT",
        }
        self.sql(";".join(f"GRANT {privs} ON sanitation_lab.{table} TO 'lab_run'@'%'" for table, privs in roles.items()))
        print(self.sql("SHOW GRANTS FOR 'lab_run'@'%'"), flush=True)
        fixture = (HERE / "eng002g13-security-fixtures.sql").read_text()
        for label in ("a", "b"):
            sha = hashlib.sha256(bytes.fromhex(self.secret["token_" + label])).hexdigest()
            fixture = fixture.replace("@TOKEN_" + label.upper() + "_SHA256@", sha)
        self.sql(fixture)

    def verify_schema(self):
        tables = ("sanitation_weighing_record", "sanitation_weighing_detail",
                  "sanitation_business_inbox", "sanitation_business_outbox")
        names = ",".join("'" + table + "'" for table in tables)
        table_rows = self.sql("SELECT TABLE_NAME,ENGINE FROM information_schema.TABLES "
                              f"WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME IN ({names}) ORDER BY TABLE_NAME")
        if set(table_rows.splitlines()) != {table + "\tInnoDB" for table in tables}:
            raise RuntimeError("Expected four InnoDB business tables")
        fields = self.sql("SELECT TABLE_NAME,COLUMN_NAME,COLUMN_TYPE,IS_NULLABLE,COALESCE(COLUMN_DEFAULT,'NULL') "
                          "FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() "
                          f"AND TABLE_NAME IN ({names}) ORDER BY TABLE_NAME,ORDINAL_POSITION")
        audit = {"id": "bigint", "tenant_id": "bigint", "creator": "varchar(64)", "create_time": "datetime",
                 "updater": "varchar(64)", "update_time": "datetime", "deleted": "bit(1)"}
        observed = {(row[0], row[1]): row[2] for row in (line.split("\t") for line in fields.splitlines())}
        if any(observed.get((table, field)) != kind for table in tables for field, kind in audit.items()):
            raise RuntimeError("Business audit fields do not match the approved schema")
        indexes = self.sql("SELECT TABLE_NAME,INDEX_NAME,NON_UNIQUE,SEQ_IN_INDEX,COLUMN_NAME "
                           "FROM information_schema.STATISTICS WHERE TABLE_SCHEMA=DATABASE() "
                           f"AND TABLE_NAME IN ({names},'sanitation_ingest_event') "
                           "ORDER BY TABLE_NAME,INDEX_NAME,SEQ_IN_INDEX")
        global_key = [row.split("\t")[4] for row in indexes.splitlines()
                      if row.startswith("sanitation_ingest_event\tuk_source_event\t0\t")]
        if global_key != ["issuer", "device_uid", "epoch", "event_seq"]:
            raise RuntimeError("Unexpected global event unique key")
        (self.work / "schema.json").write_text(json.dumps({
            "tables": [row.split("\t") for row in table_rows.splitlines()],
            "columns": [row.split("\t") for row in fields.splitlines()],
            "indexes": [row.split("\t") for row in indexes.splitlines()],
        }, indent=2))


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    mode = parser.add_mutually_exclusive_group(required=True)
    mode.add_argument("--new-private-dir", type=Path)
    mode.add_argument("--reuse-private-dir", type=Path)
    parser.add_argument("--classpath-file", type=Path)
    parser.add_argument("--java", default="java")
    parser.add_argument("--maven", default="mvn")
    parser.add_argument("--maven-cache", type=Path)
    parser.add_argument("--samples", type=Path)
    parser.add_argument("--tests")
    args = parser.parse_args()
    os.umask(0o077)
    if args.reuse_private_dir:
        if args.samples is None or not args.tests or not re.fullmatch("[A-Za-z0-9,]+", args.tests):
            parser.error("Existing lab tests require the fixed sample directory and explicit test selectors")
        run_tests(args)
        return
    if args.classpath_file is None:
        parser.error("New labs require the isolated Flyway runtime classpath")
    cp = str(ROOT / "script/database/migration-runner/target/classes") + os.pathsep
    cp += args.classpath_file.read_text().strip()
    lab = Lab(args.new_private_dir.resolve())
    lab.prepare(cp, args.java)
    print("Isolated G13 migrations and fixture bindings ready", flush=True)


def run_tests(args):
    directory = args.reuse_private_dir.resolve()
    if directory.stat().st_mode & 0o077:
        raise RuntimeError("Expected owner-only lab material")
    i = json.loads((directory / "identity.json").read_text())
    key = json.loads((directory / "secrets.json").read_text())
    for cid, external, inner in [(i["container"], i["db_port"], "3306/tcp"),
                                 (i["rabbit_container"], i["rabbit_port"], "5672/tcp")]:
        if not re.fullmatch("[a-f0-9]{64}", cid) or external in (3306, 5672):
            raise RuntimeError("Invalid fixture coordinates")
        data = json.loads(call(DOCKER + ["inspect", "-f", "{{json .NetworkSettings.Ports}}", cid]))
        if data.get(inner) != [{"HostIp": "127.0.0.1", "HostPort": str(external)}]:
            raise RuntimeError("Lab port mapping changed")
        tag = call(DOCKER + ["inspect", "-f", '{{index .Config.Labels "org.weeleng.eng002g13"}}', cid])
        if tag != "isolated":
            raise RuntimeError("Wrong lab ownership")
    configure_dead_letter(i["rabbit_container"])
    env = os.environ | {
        "ENG002G13_DATABASE_TEST": "enabled",
        "ENG002G13_DB_PORT": str(i["db_port"]),
        "ENG002G13_DB_UUID": i["uuid"],
        "ENG002G13_TOKEN_A": key["token_a"],
        "ENG002G13_TOKEN_B": key["token_b"],
        "ENG002G13_MIGRATOR_PASSWORD": key["migrator"],
        "ENG002G13_RUNTIME_PASSWORD": key["runtime"],
        "ENG002G13_RABBIT_PORT": str(i["rabbit_port"]),
        "ENG002G13_RABBIT_PASSWORD": key["ENG13_RABBIT_PASSWORD"],
    }
    extra = ["-Dmaven.repo.local=" + str(args.maven_cache)] if args.maven_cache else []
    result = subprocess.run([args.maven, "--batch-mode", "--no-transfer-progress", "-o", *extra,
                             "-pl", "yudao-server", "-am", "-Dtest=" + args.tests,
                             "-Dsurefire.failIfNoSpecifiedTests=false",
                             "-Dlogging.file.name=" + str(directory / "spring.log"),
                             "-Deng002g13.samples=" + str(args.samples.resolve()), "test"], cwd=ROOT, env=env)
    if result.returncode:
        raise SystemExit(result.returncode)


if __name__ == "__main__":
    main()
