#!/usr/bin/env python3
"""Run the two approved migration scenarios on two freshly verified local lab instances."""
import argparse
import hashlib
import json
import os
from pathlib import Path
import re
import secrets
import subprocess
import time

IMAGE = "mysql@sha256:32e5836cf9530d670b55a27114f647c7d6bca27efacb87b47f83b41e7362c378"
LABEL = "org.weeleng.eng002g12=eng002g12-isolated"
MARKER = "eng002g12-isolated"
DOCKER = ["docker", "--host=unix:///var/run/docker.sock"]
ROOT = Path(__file__).resolve().parents[3]
HISTORY = "flyway_sanitation_schema_history"
TABLES = {"sanitation_terminal", "sanitation_source_grant", "sanitation_ingest_event", "sanitation_ingest_outbox"}
INIT = "05af6ccb6ffe4e2f741655bb12780e28ef5f101ffa0ba2eebe255cfe23380ad6"


def command(args, *, data=None, env=None, show=False, expected=0):
    run = subprocess.run(args, input=data, env=env, capture_output=True, timeout=120)
    print(f"{args[0]} {args[2] if args[0] == 'docker' else args[1]} exit={run.returncode}", flush=True)
    if show:
        # Only the Runner's fixed diagnostics and schema/version summaries are printed.
        print(run.stdout.decode(errors="replace").strip(), flush=True)
        for line in run.stderr.decode(errors="replace").splitlines():
            if line.startswith(("Input refused:", "Migration or validation refused:")):
                print(line, flush=True)
    if run.returncode != expected:
        raise RuntimeError(f"{args[0]} {args[1]} unexpected exit status {run.returncode}")
    return run.stdout.decode().strip()


def require(ok, message):
    if not ok:
        raise RuntimeError(message)


class Lab:
    def __init__(self, name, port, uuid, secrets_dir, *, require_empty=True):
        require(re.fullmatch(r"eng002g12-[a-z0-9-]+", name) and name != "eng002g12-9684d07ecb-a",
                "Invalid lab container name or protected STOP-09 instance")
        require(1024 < port < 65536 and port != 3306, "Invalid lab port")
        self.name = name
        self.port = port
        self.uuid = uuid
        self.secrets_dir = secrets_dir
        image_id = command(DOCKER + ["image", "inspect", IMAGE, "-f", "{{.Id}}"])
        template = '{{.Id}} {{.Image}} {{.State.Running}} {{index .Config.Labels "org.weeleng.eng002g12"}}'
        self.cid, actual_image, running, marker = command(DOCKER + ["inspect", "-f", template, name]).split()
        require((actual_image, running, marker) == (image_id, "true", MARKER), "Container identity mismatch")
        ports = json.loads(command(DOCKER + ["inspect", "-f", "{{json .NetworkSettings.Ports}}", self.cid]))
        require({k: v for k, v in ports.items() if v} ==
                {"3306/tcp": [{"HostIp": "127.0.0.1", "HostPort": str(port)}]}, "Unsafe port mapping")
        template = '{{range .Mounts}}{{if eq .Destination "/var/lib/mysql"}}{{.Name}}{{end}}{{end}}'
        self.volume = command(DOCKER + ["inspect", "-f", template, self.cid])
        require(self.volume == name + "-data", "Unexpected data volume")
        require(command(DOCKER + ["volume", "inspect", "-f", '{{index .Labels "org.weeleng.eng002g12"}}',
                                  self.volume]) == MARKER, "Unexpected volume ownership")
        identity = ("SELECT VERSION(),@@server_uuid,@@report_host,DATABASE(),CURRENT_USER(),"
                    "@@session.time_zone,@@global.time_zone,@@system_time_zone")
        for role in ("root", "lab_migrate", "lab_audit", "lab_run"):
            schema = "NULL" if role == "lab_run" else "sanitation_lab"
            account = role + ("@localhost" if role == "root" else "@%")
            observed = self.sql(identity, role)
            require(observed.split("\t") == ["8.4.13", uuid, MARKER, schema, account, "+00:00",
                                             "+00:00", "UTC"], "SQL identity mismatch")
            print(observed, flush=True)
        if require_empty:
            require(not self.tables(), "Expected a newly created blank lab catalog")
        print(f"{self.cid} {self.volume} 127.0.0.1:{port}", flush=True)

    def verify_write_target(self, require_empty=False):
        template = '{{.Id}} {{.State.Running}} {{index .Config.Labels "org.weeleng.eng002g12"}}'
        actual = command(DOCKER + ["inspect", "-f", template, self.name])
        require(actual.split() == [self.cid, "true", MARKER], "Write target moved")
        ports = json.loads(command(DOCKER + ["inspect", "-f", "{{json .NetworkSettings.Ports}}", self.cid]))
        require({k: v for k, v in ports.items() if v} ==
                {"3306/tcp": [{"HostIp": "127.0.0.1", "HostPort": str(self.port)}]}, "Write target port moved")
        for role in ("root", "lab_migrate"):
            expected = role + ("@localhost" if role == "root" else "@%")
            actual = self.sql("SELECT @@server_uuid, @@report_host, DATABASE(), CURRENT_USER(), "
                              "@@global.time_zone, @@session.time_zone", role).split("\t")
            require(actual == [self.uuid, MARKER, "sanitation_lab", expected, "+00:00", "+00:00"],
                    "SQL write target changed")
        if require_empty:
            require(not self.tables(), "Write requires a blank catalog")

    def grant_history_lock(self):
        self.verify_write_target()
        require(HISTORY not in self.tables(), "History privilege preparation requires no existing history table")
        self.sql(f"GRANT CREATE, UPDATE ON `sanitation_lab`.`{HISTORY}` TO 'lab_migrate'@'%'", "root")
        grants = self.sql("SHOW GRANTS", "lab_migrate")
        print(grants, flush=True)
        entries = grants.splitlines()
        exact = re.fullmatch(rf"GRANT ([A-Z, ]+) ON `sanitation_lab`\.`{HISTORY}` TO `lab_migrate`@`%`", entries[-1])
        require(len(entries) == 3 and entries[1].startswith("GRANT SELECT, INSERT, CREATE, REFERENCES, INDEX, ALTER ON ")
                and exact and set(exact.group(1).split(", ")) == {"CREATE", "UPDATE"},
                "Unexpected migration grant")

    def secret(self, role):
        value = (self.secrets_dir / f"{self.name}.{role}").read_text().strip()
        require(re.fullmatch(r"[0-9a-f]{32,128}", value), "Invalid generated lab credential")
        return value

    def sql(self, query, role="lab_audit", expected=0):
        query = query.encode() if isinstance(query, str) else query
        if role == "root":
            client = 'export MYSQL_PWD="$(cat /run/labroot)"; exec mysql -uroot -NB sanitation_lab'
            return command(DOCKER + ["exec", "-i", self.cid, "bash", "-c", client],
                           data=query + b";\n", expected=expected)
        catalog = [] if role == "lab_run" and b"DATABASE()" in query else ["sanitation_lab"]
        client = 'read -r MYSQL_PWD; export MYSQL_PWD; exec mysql "$@"'
        return command(DOCKER + ["run", "--pull=never", "--rm", "-i", "--read-only",
                                 "--network=host", "--cap-drop=ALL", "--label", LABEL,
                                 "--entrypoint", "bash", IMAGE, "-c", client, "mysql", "--no-defaults",
                                 "--ssl-mode=REQUIRED", "-NB", "-h127.0.0.1", "-P", str(self.port),
                                 "-u", role, *catalog], data=(self.secret(role).encode() + b"\n" + query + b";\n"),
                       expected=expected)

    def tables(self):
        return set(self.sql("SHOW TABLES", "root").splitlines())

    def migrate(self, action, java, cp, *, overrides=None, expected=0):
        try:
            if action in ("migrate", "baseline") and overrides is None and expected == 0:
                self.verify_write_target()
            env = dict(os.environ, ENG002G12_ENV=MARKER, ENG002G12_UUID=self.uuid,
                       ENG002G12_URL=f"jdbc:mysql://127.0.0.1:{self.port}/sanitation_lab",
                       ENG002G12_HISTORY=HISTORY, ENG002G12_MIGRATOR_PASSWORD=self.secret("lab_migrate"))
            env.update(overrides or {})
            result = command([java, "-cp", cp, "cn.iocoder.sanitation.tools.Runner", action,
                              "lab", str(ROOT / "db/migration")], env=env, expected=expected, show=True)
            return result
        except RuntimeError:
            # Preserve the stopped catalog and record any visible history without repair or cleanup.
            print("Stopped catalog tables:", sorted(self.tables()), flush=True)
            if HISTORY in self.tables():
                print(self.sql(f"SELECT installed_rank,version,script,success FROM {HISTORY}", "root"),
                      flush=True)
            raise


def create_a2(secrets_dir):
    name = "eng002g12-a2-" + secrets.token_hex(5)
    secrets_dir.mkdir(mode=0o700, parents=True, exist_ok=False)
    for role in ("root", "lab_migrate", "lab_run", "lab_audit"):
        with (secrets_dir / f"{name}.{role}").open("x") as f:
            f.write(secrets.token_hex(32) + "\n")
    rootfile = (secrets_dir / f"{name}.root").resolve()
    volume = command(DOCKER + ["volume", "create", "--label", LABEL, name + "-data"])
    command(DOCKER + ["run", "--pull=never", "-d", "--name", name, "--label", LABEL,
                      "-p", "127.0.0.1::3306", "-v", volume + ":/var/lib/mysql",
                      "--mount", f"type=bind,source={rootfile},target=/run/labroot,readonly",
                      "--entrypoint", "bash", "-e", "MYSQL_ROOT_HOST=localhost",
                      "-e", "MYSQL_DATABASE=sanitation_lab", "-e", "TZ=UTC", IMAGE, "-c",
                      "read -r MYSQL_ROOT_PASSWORD < /run/labroot; export MYSQL_ROOT_PASSWORD; "
                      "exec docker-entrypoint.sh mysqld --report-host=eng002g12-isolated "
                      "--default-time-zone=+00:00 --skip-log-bin"])
    cid = command(DOCKER + ["inspect", "-f", "{{.Id}}", name])
    ports = json.loads(command(DOCKER + ["inspect", "-f", "{{json .NetworkSettings.Ports}}", cid]))
    published, = ports["3306/tcp"]
    require(published["HostIp"] == "127.0.0.1" and int(published["HostPort"]) not in (3306, 32768, 32769),
            "Fresh instance has an unexpected mapping")
    port = int(published["HostPort"])
    admin = DOCKER + ["exec", "-i", cid, "bash", "-c",
                      'export MYSQL_PWD="$(cat /run/labroot)"; exec mysql -uroot -NB sanitation_lab']
    identity = b"SELECT @@skip_networking,VERSION(),@@server_uuid,@@report_host,DATABASE(),CURRENT_USER(),@@session.time_zone;\n"
    for _ in range(60):
        probe = subprocess.run(admin, input=identity, capture_output=True, timeout=4)
        if probe.returncode == 0 and probe.stdout.startswith(b"0\t"):
            break
        time.sleep(2)
    else:
        raise RuntimeError("Fresh MySQL instance was not ready")
    status = probe.stdout.decode().strip().split("\t")
    require(status[:2] == ["0", "8.4.13"] and status[3:] ==
            [MARKER, "sanitation_lab", "root@localhost", "+00:00"], "Fresh database identity mismatch")
    uuid = status[2]
    require(uuid not in {"228ca61e-f78b-11f1-b7b7-46c74fa29921", "22f3a8ac-f78b-11f1-a035-461e336fc1d5"}
            and re.fullmatch("[a-f0-9-]{36}", uuid), "Fresh database UUID mismatch")
    require(command(admin, data=b"SHOW TABLES;\n") == "", "Fresh database must be empty")
    print(f"A2 owned resources name={name} cid={cid} volume={volume} port={port} uuid={uuid}", flush=True)
    statements = []
    for role in ("lab_migrate", "lab_run", "lab_audit"):
        password = (secrets_dir / f"{name}.{role}").read_text().strip()
        require(re.fullmatch("[a-f0-9]{64}", password), "Invalid generated password")
        statements.append(f"CREATE USER '{role}'@'%' IDENTIFIED BY '{password}' REQUIRE SSL;")
    statements += [
        "GRANT SELECT, INSERT, CREATE, REFERENCES, INDEX, ALTER ON `sanitation\\_lab`.* TO 'lab_migrate'@'%';",
        "GRANT SELECT ON `sanitation\\_lab`.* TO 'lab_audit'@'%';",
    ]
    command(admin, data="\n".join(statements).encode())
    return Lab(name, port, uuid, secrets_dir)


def schemas(lab, tables):
    snapshot = {}
    for table in sorted(tables):
        require(re.fullmatch(r"[a-zA-Z0-9_]+", table), "Unexpected table name")
        # Store a digest of each SHOW CREATE result, excluding any seeded row values.
        ddl = lab.sql(f"SHOW CREATE TABLE `{table}`", "root")
        snapshot[table] = hashlib.sha256(ddl.encode()).hexdigest()
    return snapshot


def verify_migrated(lab, baseline):
    rows = lab.sql(f"SELECT version,type,success FROM {HISTORY} ORDER BY installed_rank").splitlines()
    expected = (["0\tBASELINE\t1"] if baseline else []) + ["0001\tSQL\t1", "0002\tSQL\t1"]
    # Flyway may display versions without leading zeroes.
    normalized = lambda rows: [(int(v), t, success) for v, t, success in (r.split("\t") for r in rows)]
    require(normalized(rows) == normalized(expected), "Unexpected Flyway history")
    print("\n".join(rows), flush=True)
    print(json.dumps(schemas(lab, TABLES), sort_keys=True), flush=True)


def verify_runtime(lab):
    lab.verify_write_target()
    for table in sorted(TABLES):
        privileges = "SELECT, UPDATE" if table in {"sanitation_terminal", "sanitation_source_grant"} else "SELECT, INSERT"
        lab.sql(f"GRANT {privileges} ON `sanitation_lab`.`{table}` TO 'lab_run'@'%'", "root")
    grants = lab.sql("SHOW GRANTS", "lab_run")
    print(grants, flush=True)
    require(len(grants.splitlines()) == 5 and HISTORY not in grants
            and all(f"`{table}` TO `lab_run`@`%`" in grants for table in TABLES),
            "Invalid runtime grant scope")
    lab.sql("START TRANSACTION; SELECT id FROM sanitation_terminal FOR UPDATE; "
            "SELECT id FROM sanitation_source_grant FOR UPDATE; ROLLBACK", "lab_run")
    for sql in (
        f"SELECT * FROM {HISTORY} LIMIT 0",
        "UPDATE sanitation_ingest_event SET credential_version=0 WHERE 0",
        "DELETE FROM sanitation_ingest_event WHERE 0",
        "DELETE FROM sanitation_ingest_outbox WHERE 0",
    ):
        lab.sql(sql, "lab_run", expected=1)
    lab.sql("UPDATE sanitation_terminal SET credential_version=0 WHERE 0", "lab_migrate", expected=1)
    # Synthetic SQL fixture only. Bounded to one rolled-back runtime transaction.
    observed = lab.sql("""
START TRANSACTION;
INSERT INTO sanitation_ingest_event (
    issuer,device_uid,epoch,event_seq,raw_payload,payload_sha256,api_major,message_version,
    device_event_version,device_event_time,server_observed_time,terminal_id,source_grant_id,
    project_id,vehicle_id,credential_version,grant_version,tenant_id
) VALUES
    (_binary'Lab',_binary'A',18446744073709551615,18446744073709551615,0x00ff,UNHEX(SHA2(0x00ff,256)),
     1,_binary'Msg',_binary'Dev','2026-12-13 23:59:59.987','2026-12-14 00:00:00.123',1,1,1,1,1,1,1),
    (_binary'lab',_binary'A',18446744073709551615,18446744073709551615,0xff00,UNHEX(SHA2(0xff00,256)),
     1,_binary'msg',_binary'dev',NULL,'2026-12-14 00:00:00.123',1,1,1,1,1,1,1);
SELECT HEX(issuer),epoch,event_seq,HEX(raw_payload),HEX(message_version),HEX(device_event_version),
       device_event_time,server_observed_time,@@session.time_zone
FROM sanitation_ingest_event WHERE tenant_id=1 ORDER BY issuer;
ROLLBACK
""", "lab_run")
    expected = [
        "4C6162\t18446744073709551615\t18446744073709551615\t00FF\t4D7367\t446576\t2026-12-13 23:59:59.987\t2026-12-14 00:00:00.123\t+00:00",
        "6C6162\t18446744073709551615\t18446744073709551615\tFF00\t6D7367\t646576\tNULL\t2026-12-14 00:00:00.123\t+00:00",
    ]
    require(observed.splitlines() == expected, "Raw bytes, logical identity or UTC time failed round trip")
    require(lab.sql("SELECT COUNT(*) FROM sanitation_ingest_event", "lab_run") == "0", "Fixture rollback failed")
    print("Synthetic values / actual MySQL runtime-account round trip", observed, sep="\n", flush=True)


def failure_fixture(lab, java, cp):
    lab.verify_write_target(require_empty=True)
    # Intentionally omit history UPDATE in this dedicated fixture only.
    lab.migrate("migrate", java, cp, expected=1)
    tables = {"sanitation_terminal", "sanitation_source_grant", HISTORY}
    require(lab.tables() == tables, "Unexpected failure fixture shape")
    require(lab.sql(f"SELECT COUNT(*) FROM {HISTORY}") == "0", "Expected empty failed history")
    fingerprints = schemas(lab, tables)
    # Read-only validation enters catalog guards and must never reach Flyway.
    lab.migrate("validate", java, cp, expected=2)
    require(schemas(lab, tables) == fingerprints, "Validation changed failure fixture")
    print("Expected failure preserved and residual catalog refused", flush=True)


def catalog_fixture(lab, java, cp):
    lab.verify_write_target(require_empty=True)
    # Manually populated history solely for guard testing, with no Flyway writes allowed.
    lab.sql(f"CREATE TABLE {HISTORY} (installed_rank INT PRIMARY KEY, version VARCHAR(50), "
            "type VARCHAR(20), script VARCHAR(1000), success BOOLEAN)", "root")
    lab.sql(f"INSERT INTO {HISTORY} VALUES (1,'0001','SQL','V0001__sanitation_device.sql',0)", "root")
    lab.migrate("validate", java, cp, expected=2)
    require(lab.tables() == {HISTORY}, "Failed history rejection changed fixture tables")
    lab.sql(f"UPDATE {HISTORY} SET success=1", "root")
    lab.migrate("validate", java, cp, expected=2)
    require(lab.tables() == {HISTORY}, "Missing applied tables rejection changed fixture tables")
    lab.sql("CREATE TABLE sanitation_terminal (id INT PRIMARY KEY); "
            "CREATE TABLE sanitation_source_grant (id INT PRIMARY KEY)", "root")
    lab.migrate("validate", java, cp, expected=2)
    expected = {HISTORY, "sanitation_terminal", "sanitation_source_grant"}
    require(lab.tables() == expected, "Malformed applied table rejection changed fixture tables")
    lab.sql("CREATE TABLE flyway_schema_history (id INT PRIMARY KEY)", "root")
    lab.migrate("validate", java, cp, expected=2)
    require(lab.tables() == expected | {"flyway_schema_history"}, "Conflicting history rejection changed fixture tables")
    print("Failed record, missing table, malformed table and conflicting history refused", flush=True)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    choice = parser.add_mutually_exclusive_group(required=True)
    choice.add_argument("--a", nargs=3, metavar=("CONTAINER", "PORT", "UUID"))
    choice.add_argument("--create-a2", type=Path, metavar="NEW_SECRETS_DIR")
    choice.add_argument("--failure-fixture", type=Path, metavar="NEW_SECRETS_DIR")
    choice.add_argument("--catalog-fixture", type=Path, metavar="NEW_SECRETS_DIR")
    choice.add_argument("--business-fixture", type=Path, metavar="NEW_SECRETS_DIR")
    parser.add_argument("--b", nargs=3, metavar=("CONTAINER", "PORT", "UUID"))
    parser.add_argument("--secrets-dir", type=Path)
    parser.add_argument("--a-secrets-dir", type=Path)
    parser.add_argument("--recheck", action="store_true", help="Validate and repeat previously successful A2/B only")
    parser.add_argument("--classpath-file", type=Path, required=True)
    parser.add_argument("--java", default="java")
    args = parser.parse_args()
    cp = str(ROOT / "script/database/migration-runner/target/classes") + os.pathsep
    cp += args.classpath_file.read_text().strip()
    if args.failure_fixture:
        require(args.b is None and args.secrets_dir is None, "Failure fixture must not use pre-existing targets")
        failure_fixture(create_a2(args.failure_fixture), args.java, cp)
        return
    if args.catalog_fixture:
        require(args.b is None and args.secrets_dir is None, "Catalog fixture must not use pre-existing targets")
        catalog_fixture(create_a2(args.catalog_fixture), args.java, cp)
        return
    if args.business_fixture:
        require(args.b is None and args.secrets_dir is None, "Business fixture must not use pre-existing targets")
        lab = create_a2(args.business_fixture)
        lab.grant_history_lock()
        lab.migrate("migrate", args.java, cp)
        lab.migrate("validate", args.java, cp)
        verify_runtime(lab)
        print(f"Business fixture name={lab.name} port={lab.port} uuid={lab.uuid}", flush=True)
        return
    require(args.b is not None and args.secrets_dir is not None, "Scenario B and its lab credential directory required")
    if args.recheck:
        require(args.a and args.a_secrets_dir, "Successful A2 identity and credentials required")
        a = Lab(args.a[0], int(args.a[1]), args.a[2], args.a_secrets_dir, require_empty=False)
        b = Lab(args.b[0], int(args.b[1]), args.b[2], args.secrets_dir, require_empty=False)
        require(a.cid != b.cid and a.uuid != b.uuid and a.volume != b.volume, "Expected two separate lab instances")
        fixture = (ROOT / "sql/mysql/ruoyi-vue-pro.sql").read_bytes()
        require(hashlib.sha256(fixture).hexdigest() == INIT, "RuoYi fixture SHA-256 mismatch")
        ruoyi = {x.decode() for x in re.findall(rb"(?im)^CREATE TABLE `([a-zA-Z0-9_]+)`", fixture)}
        for lab, baseline, expected in ((a, False, TABLES | {HISTORY}), (b, True, TABLES | {HISTORY} | ruoyi)):
            require(lab.tables() == expected, "Unexpected migrated catalog")
            history_before = lab.sql(f"SELECT * FROM {HISTORY}")
            structures = schemas(lab, TABLES)
            lab.migrate("validate", args.java, cp)
            require("applied=0" in lab.migrate("migrate", args.java, cp), "Repeat executed migrations")
            require(lab.tables() == expected and lab.sql(f"SELECT * FROM {HISTORY}") == history_before
                    and schemas(lab, TABLES) == structures, "Repeat changed history or structure")
            verify_migrated(lab, baseline)
        print("Validated and repeated both existing isolation scenarios", flush=True)
        return
    b = Lab(args.b[0], int(args.b[1]), args.b[2], args.secrets_dir)
    a = create_a2(args.create_a2) if args.create_a2 else Lab(args.a[0], int(args.a[1]), args.a[2], args.secrets_dir)
    require(a.cid != b.cid and a.port != b.port and a.uuid != b.uuid and a.volume != b.volume,
            "Scenarios must use independent instances")

    for overrides, result in (
        ({"ENG002G12_URL": f"jdbc:mysql://127.0.0.1:{a.port}/not_sanitation_lab"}, 2),
        ({"ENG002G12_UUID": b.uuid}, 2),
        ({"ENG002G12_URL": "jdbc:mysql://127.0.0.1:3306/sanitation_lab"}, 2),
        ({"ENG002G12_HISTORY": "flyway_schema_history"}, 2),
    ):
        a.migrate("migrate", args.java, cp, overrides=overrides, expected=result)
        require(not a.tables(), "Rejected migration changed the catalog")

    a.grant_history_lock()
    a.migrate("migrate", args.java, cp)
    a.migrate("validate", args.java, cp)
    before_repeat = schemas(a, TABLES)
    history_before = a.sql(f"SELECT * FROM {HISTORY}")
    require("applied=0" in a.migrate("migrate", args.java, cp), "Repeated migration changed the catalog")
    require(schemas(a, TABLES) == before_repeat and a.sql(f"SELECT * FROM {HISTORY}") == history_before,
            "Repeat altered history or table structure")
    require(a.tables() == TABLES | {HISTORY}, "Unexpected empty-scenario tables")
    verify_migrated(a, False)
    verify_runtime(a)
    print("A2 empty scenario passed", flush=True)

    raw = (ROOT / "sql/mysql/ruoyi-vue-pro.sql").read_bytes()
    require(hashlib.sha256(raw).hexdigest() == INIT, "RuoYi fixture differs from fixed Base")
    b.verify_write_target(require_empty=True)
    b.sql(raw, "root")
    before_tables = b.tables()
    fixture_tables = {x.decode() for x in re.findall(rb"(?im)^CREATE TABLE `([a-zA-Z0-9_]+)`", raw)}
    require(before_tables == fixture_tables and not (TABLES | {HISTORY}) & before_tables,
            "Unexpected imported RuoYi catalog")
    before = schemas(b, before_tables)
    b.grant_history_lock()
    b.migrate("baseline", args.java, cp)
    b.migrate("migrate", args.java, cp)
    b.migrate("validate", args.java, cp)
    require(b.tables() == before_tables | TABLES | {HISTORY}, "Unexpected upgraded tables")
    require(schemas(b, before_tables) == before, "RuoYi structure changed during migration")
    verify_migrated(b, True)
    verify_runtime(b)
    print("Empty and existing RuoYi schema migration scenarios complete", flush=True)


if __name__ == "__main__":
    main()
