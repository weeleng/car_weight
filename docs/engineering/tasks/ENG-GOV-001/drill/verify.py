"""Governance recovery drill on Git-delivered, synthetic documents."""
import argparse
import hashlib
from pathlib import Path
import re
import sys


def require(condition, reason):
    if not condition:
        raise ValueError(reason)


def verify(root, temporary, stage):
    task = (root / "TASK.md").read_text()
    progress = (root / "PROGRESS.md").read_text()
    checkpoint = (root / "CHECKPOINT.md").read_text()
    evidence = (root / "EVIDENCE.md").read_text()
    require(all(f"DEMO-{letter}" in task for letter in "ABC"), "MISSING_SCOPE")
    require("| DEMO-A | DONE |" in progress and "Next: DEMO-B" in checkpoint, "STAGE_CONFLICT")
    require("| DEMO-C | BLOCKED |" in progress and "Approval: DEMO-DEC PENDING" in checkpoint, "APPROVAL_CONFLICT")
    m = re.search(r"^Evidence SHA-256: ([0-9a-f]{64})$", evidence, re.M)
    require(m is not None and (root / "result.txt").exists(), "EVIDENCE_MISSING")
    require(hashlib.sha256((root / "result.txt").read_bytes()).hexdigest() == m[1], "EVIDENCE_HASH_CONFLICT")
    if stage == "initial":
        require("| DEMO-B | TODO |" in progress and not (root / "draft.md").exists(), "UNEXPECTED_WORK")
    else:
        require("| DEMO-B | WIP |" in progress and (root / "draft.md").is_file(), "WIP_MISSING")
        require("Required revalidation:" in checkpoint and "待复验" in (root / "draft.md").read_text(),
                "WIP_REVALIDATION_UNKNOWN")
    print(f"stage={stage}, A=DONE, B=NEXT, C=BLOCKED, evidence=VALID, approval=PENDING")
    if not (temporary / "temp-only.txt").exists():
        print("EVIDENCE_PARTIAL, temporary evidence absent, rerun or obtain source")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("stage", choices=("initial", "wip"))
    parser.add_argument("--root", type=Path, default=Path(__file__).resolve().parent)
    parser.add_argument("--temporary", type=Path, required=True)
    args = parser.parse_args()
    try:
        verify(args.root, args.temporary, args.stage)
    except (OSError, ValueError) as error:
        print(f"BLOCKED: {error}", file=sys.stderr)
        return 2
    return 0


if __name__ == "__main__":
    sys.exit(main())
