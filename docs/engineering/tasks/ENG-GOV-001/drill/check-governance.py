"""Review governance links, task inventory, append-only rules and Git scope."""
import argparse
from pathlib import Path
import re
import subprocess
import unicodedata


def git(*args):
    return subprocess.check_output(["git", *args]).decode()


def ensure(condition, reason):
    if not condition:
        raise SystemExit(reason)


def markdown(text):
    return re.sub(r"(?ms)^```[^\n]*\n.*?^```[ \t]*$", "", text)


def anchors(text):
    keys = set(re.findall(r'<a (?:name|id)="([^"]+)"', text))
    for title in re.findall(r"(?m)^#{1,6}\s+(.+?)\s*$", markdown(text)):
        clean = "".join(c for c in title.lower()
                        if c in " -_" or unicodedata.category(c)[0] in "LMN")
        keys.add(clean.replace(" ", "-"))
    return keys


def links(files):
    checked = 0
    for path in files:
        # Task transcripts are archival and may contain illustrative or historical paths.
        if path.suffix != ".md" or path.name in {"ENG-002G-02-task-original.md"} or (
                path.name == "TASK.md" and path.parent.name == "ENG-GOV-001"):
            continue
        for target in re.findall(r"\]\(([^)\s]+)\)", markdown(path.read_text())):
            if target.startswith(("https://", "http://")):
                continue
            source, _, anchor = target.partition("#")
            dest = (path.parent / source) if source else path
            ensure(dest.exists(), f"broken link {path}: {target}")
            if anchor:
                ensure(anchor in anchors(dest.read_text()), f"broken anchor {path}: {target}")
            checked += 1
    return checked


def task_inventory():
    table = Path("docs/engineering/TASK_REGISTER.md").read_text()
    rows = []
    for line in table.splitlines():
        fields = [f.strip() for f in line.split("|")[1:-1]]
        if fields and re.fullmatch(r"(?:ENG|ENV|UPSTREAM)-[A-Z0-9-]+", fields[0]):
            ensure(len(fields) == 15, f"invalid task row: {fields[0]}")
            rows.append(fields)
    ids = {row[0] for row in rows}
    ensure(len(ids) == len(rows) == 37, "task IDs must be unique and complete")
    graph = {}
    states = {"PLANNED", "AUTHORIZED", "IN_PROGRESS", "VALIDATING", "PAUSED", "BLOCKED",
              "REVIEW_PENDING", "MERGED", "CLOSED", "CANCELLED", "UNKNOWN", "见任务分支"}
    for key, parent, _, prerequisites, status, *tail in rows:
        ensure(status in states, f"invalid status {key}")
        graph[key] = [] if prerequisites == "—" else prerequisites.split("、")
        ensure(set(graph[key]) <= ids, f"missing prerequisite {key}")
        ensure(parent == "—" or parent in ids, f"missing parent {key}")
        for next_task in tail[-2].split("、"):
            ensure(next_task == "—" or next_task in ids, f"unknown next task {key}")
    checked = set()

    def visit(key, trail):
        ensure(key not in trail, f"cyclic task dependency: {trail} -> {key}")
        if key in checked:
            return
        for predecessor in graph[key]:
            visit(predecessor, trail | {key})
        checked.add(key)

    for key in ids:
        visit(key, set())
    ensure(sum(row[4] == "MERGED" for row in rows) == 33, "historical merge count")
    ensure(sum(row[0] == "ENG-002G-03" and row[4] == "PLANNED" for row in rows) == 1, "G-03 gate")
    return len(rows)


def structure():
    templates = Path("docs/engineering/templates")
    required = {
        "task-template.md": ("TASK.md", "原始授权", "授权变更", "PROGRESS.md", "DELIVERY.md", "禁止事项"),
        "checkpoint-template.md": ("Task ID", "Previous Checkpoint SHA", "Completed Subtasks", "Incomplete Subtasks",
                                   "Remote Persistence State", "User-Owned Changes", "Authorization Reference",
                                   "Required Revalidation", "Evidence References"),
        "evidence-template.md": ("Evidence ID", "对应 SHA", "实际退出码", "校验值", "保留期限",
                                 "远程可访问状态", "复现步骤", "尚未验证范围"),
    }
    for filename, fields in required.items():
        text = (templates / filename).read_text()
        ensure(all(field in text for field in fields), f"missing template field {filename}")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("base")
    args = parser.parse_args()
    ensure(re.fullmatch(r"[a-f0-9]{40}", args.base), "provide the full task base SHA")
    subprocess.run(["git", "diff", "--check", args.base], check=True)
    subprocess.run(["git", "diff", "--cached", "--check"], check=True)
    paths = git("diff", "--name-only", args.base).splitlines()
    permitted_edits = {
        "AGENTS.md", "docs/architecture/README.md", "docs/engineering/codex-workflow.md",
        "docs/engineering/validation-matrix.md",
    }
    base_files = set(git("ls-tree", "-r", "--name-only", args.base).splitlines())
    ensure(set(paths) & base_files == permitted_edits, "modified unexpected baseline files")
    secret = re.compile(r"BEGIN (?:[A-Z]+ )?PRIVATE KEY|gh[pousr]_[A-Za-z0-9]{30,}|github_pat_[A-Za-z0-9_]{30,}"
                        r"|(?:AKIA|ASIA)[A-Z0-9]{16}|(?:https?|amqps?|mysql|redis)://[^ /:]+:[^ /@]+@")
    for file in paths:
        path = Path(file)
        ensure(file in permitted_edits or file.startswith("docs/engineering/"), f"outside scope: {file}")
        ensure(path.is_file() and not path.is_symlink(), f"missing/custom path {file}")
        current = path.read_text()
        if file in permitted_edits:
            ensure(current.startswith(git("show", f"{args.base}:{file}").rstrip("\n") + "\n"),
                   f"baseline rule changed: {file}")
        if path.name != "check-governance.py":
            ensure(not secret.search(current), f"credential-shaped text in {file}")
    structure()
    total = task_inventory()
    local_links = links([Path(file) for file in paths])
    print(f"PASS {len(paths)} scoped files, {local_links} local links and anchors, {total} unique task rows")
    print("PASS workflow append-only, templates, dependencies, approval and BLOCK source scope, credential patterns")


if __name__ == "__main__":
    main()
