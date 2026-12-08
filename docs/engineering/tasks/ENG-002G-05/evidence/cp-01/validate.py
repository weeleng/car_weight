"""Offline CP-01 candidate contract tests. No HTTP service, database, or authentication."""
import base64
import binascii
from copy import deepcopy
import hashlib
import json
from pathlib import Path
import unittest

import yaml
from jsonschema import Draft202012Validator, FormatChecker
from openapi_spec_validator import validate

ROOT = Path(__file__).resolve().parents[2] / "contracts/cp-01"
SCHEMA = json.loads((ROOT / "schemas/ingest.schema.json").read_text())
API = yaml.safe_load((ROOT / "openapi.yaml").read_text())
IDENTITY = ("issuer", "deviceUid", "epoch", "eventSeq")
BODY_LIMIT = 262144

def example(name):
    return json.loads((ROOT / f"examples/{name}.json").read_text())

def validator(name):
    return Draft202012Validator({**SCHEMA, "$ref": f"#/$defs/{name}"},
                                format_checker=FormatChecker())

def identity_key(identity):
    if not 0 < int(identity["epoch"]) <= 2**64 - 1 or not 0 < int(identity["eventSeq"]) < 2**64 - 1:
        raise ValueError("IDENTITY_RANGE")
    return tuple(identity[key] for key in IDENTITY)

def parse_request(raw, single=True):
    if len(raw) > BODY_LIMIT:
        raise ValueError("BODY_LIMIT")
    def unique_object(items):
        obj = dict(items)
        if len(obj) != len(items):
            raise ValueError("DUPLICATE_JSON_PROPERTY")
        return obj
    def reject_constant(value):
        raise ValueError(f"INVALID_JSON_CONSTANT:{value}")
    data = json.loads(raw.decode("utf-8"), object_pairs_hook=unique_object, parse_constant=reject_constant)
    validator("SingleRequest" if single else "BatchRequest").validate(data)
    seen = {}
    for event in data["events"]:
        source, original, weighing = (event[k] for k in ("source", "original", "weighing"))
        key = identity_key(source["identity"])
        try:
            value = base64.b64decode(original["bytes"], validate=True)
        except binascii.Error as exc:
            raise ValueError("ORIGINAL_ENCODING") from exc
        if not value or len(value) > 8192 or base64.b64encode(value).decode() != original["bytes"]:
            raise ValueError("ORIGINAL_ENCODING")
        digest = hashlib.sha256(value).hexdigest()
        if digest != original["sha256"]:
            raise ValueError("ORIGINAL_DIGEST")
        if key in seen:
            raise ValueError("DUPLICATE_IN_BATCH" if seen[key] == digest else "CONFLICT_IN_BATCH")
        seen[key] = digest
        if (source["occurredAt"] is None) != (source["timeQuality"] == "UNKNOWN"):
            raise ValueError("TIME_QUALITY")
        child = weighing["role"] == "CHILD"
        if any((name in weighing) != child for name in ("parent", "bucketOrdinal")):
            raise ValueError("PARENT_FIELDS")
        if child and identity_key(weighing["parent"]) == key:
            raise ValueError("SELF_PARENT")
        if weighing["weightQuality"] == "VALID" and weighing["netG"] is None:
            raise ValueError("WEIGHT_QUALITY")
    return data, seen

def encoded(data):
    return json.dumps(data, allow_nan=False).encode("utf-8")

def response_check(data):
    validator("Response").validate(data)
    for outcome in data["results"]:
        identity_key(outcome["identity"])
        p = outcome.get("platform", {})
        committed = outcome["code"] in {"COMMITTED", "DUPLICATE_COMMITTED"}
        if committed != (p.get("submissionState") == "COMMITTED"):
            raise ValueError("COMMIT_STATE")
        if any((name in p) != committed for name in ("committedAt", "recordId")):
            raise ValueError("COMMIT_FIELDS")

class ContractTest(unittest.TestCase):
    def test_openapi_and_schema(self):
        Draft202012Validator.check_schema(SCHEMA)
        validate(API, base_uri=(ROOT / "openapi.yaml").as_uri())
        def check_ref(value):
            if isinstance(value, dict):
                if "$ref" in value:
                    path, section = value["$ref"].split("#/$defs/")
                    self.assertEqual(path, "./schemas/ingest.schema.json")
                    self.assertIn(section, SCHEMA["$defs"])
                for child in value.values():
                    check_ref(child)
            elif isinstance(value, list):
                for child in value:
                    check_ref(child)
        check_ref(API)
        for route in API["paths"].values():
            if "post" in route:
                self.assertEqual(route["post"]["x-candidate-max-body-bytes"], BODY_LIMIT)

    def test_single_versions_cross_terminal_and_precision(self):
        pad, a = parse_request(encoded(example("pad-single")))
        host, b = parse_request(encoded(example("vehicle-single")))
        self.assertEqual(a, b)
        self.assertEqual(pad["events"][0]["original"], host["events"][0]["original"])
        self.assertNotEqual(pad["terminalId"], host["terminalId"])
        self.assertEqual(pad["events"][0]["source"]["identity"]["eventSeq"], "9007199254740993")
        self.assertEqual(pad["events"][0]["weighing"]["netG"], 0)

    def test_batch_parent_rfid_unknown_time(self):
        batch, seen = parse_request(encoded(example("multi-bucket-batch")), single=False)
        parent, child = batch["events"]
        self.assertEqual(child["weighing"]["parent"], parent["source"]["identity"])
        self.assertIsNone(child["source"]["occurredAt"])
        self.assertEqual(child["weighing"]["rfid"]["rawUidHex"], "00A1")
        self.assertEqual(len(seen), 2)

    def test_invalid_structures(self):
        cases = (
            ("required", "remove", ("terminalId",), None),
            ("type", "set", ("terminalType",), 7),
            ("date", "set", ("sentAt",), "2026-02-30T09:01:01Z"),
            ("weight format", "set", ("events",0,"weighing","netG"), "0"),
            ("weight overflow", "set", ("events",0,"weighing","netG"), 2**31),
            ("JSON unsafe integer", "set", ("events",0,"source","identity","eventSeq"), 2**53+1),
            ("RFID", "set", ("events",0,"weighing","rfid","rawUidHex"), "0x1"),
            ("version", "set", ("schemaVersion",), "2.0"),
            ("unknown event", "set", ("events",0,"source","eventType"), "UNREVIEWED"),
            ("platform forgery", "set", ("events",0,"platform"), {"submissionState":"COMMITTED"}),
            ("terminal in original", "set", ("events",0,"original","operatorRef"), "fixture-user"),
            ("terminal in source", "set", ("events",0,"source","vehicleRef"), "fixture-vehicle"),
            ("tenant claim", "set", ("tenantId",), "fixture-tenant"),
        )
        for name, op, path, value in cases:
            with self.subTest(name=name):
                data = example("pad-single")
                target = data
                for k in path[:-1]:
                    target = target[k]
                if op == "remove":
                    del target[path[-1]]
                else:
                    target[path[-1]] = value
                self.assertFalse(validator("SingleRequest").is_valid(data))

    def test_limits_and_duplicate_property(self):
        data = example("pad-single")
        data["events"] *= 51
        self.assertFalse(validator("BatchRequest").is_valid(data))
        self.assertFalse(validator("SingleRequest").is_valid(example("multi-bucket-batch")))
        with self.assertRaisesRegex(ValueError,"BODY_LIMIT"):
            parse_request(encoded(example("pad-single")).ljust(BODY_LIMIT+1,b" "))
        with self.assertRaisesRegex(ValueError,"DUPLICATE_JSON_PROPERTY"):
            parse_request(b'{"requestId":"a","requestId":"b"}')

    def test_semantic_guards(self):
        data = example("pad-single")
        event = data["events"][0]
        for value in ("18446744073709551616","18446744073709551615","0"):
            with self.subTest(value=value):
                event["source"]["identity"]["eventSeq"] = value
                with self.assertRaisesRegex(ValueError,"IDENTITY_RANGE"):
                    parse_request(encoded(data))
        event["source"]["identity"]["eventSeq"] = "18446744073709551614"
        event["weighing"]["netG"] = -1
        parse_request(encoded(data))
        event["original"]["bytes"] = base64.b64encode(b"synthetic-altered-original").decode()
        with self.assertRaisesRegex(ValueError,"ORIGINAL_DIGEST"):
            parse_request(encoded(data))

    def test_same_and_conflicting_in_batch(self):
        data = example("pad-single")
        data["events"].append(deepcopy(data["events"][0]))
        with self.assertRaisesRegex(ValueError,"DUPLICATE_IN_BATCH"):
            parse_request(encoded(data),single=False)
        other = data["events"][1]["original"]
        raw = b"synthetic-different-original"
        other.update(bytes=base64.b64encode(raw).decode(),sha256=hashlib.sha256(raw).hexdigest())
        with self.assertRaisesRegex(ValueError,"CONFLICT_IN_BATCH"):
            parse_request(encoded(data),single=False)

    def test_compatibility_and_responses(self):
        host = example("vehicle-single")
        host["schemaVersion"] = "1.0"
        self.assertFalse(validator("SingleRequest").is_valid(host))
        for name in ("accepted-response","committed-response","duplicate-response","conflict-response"):
            with self.subTest(name=name):
                response_check(example(name))
        validator("Error").validate(example("invalid-response"))
        corrupt = example("accepted-response")
        corrupt["results"][0]["code"] = "COMMITTED"
        with self.assertRaisesRegex(ValueError,"COMMIT_STATE"):
            response_check(corrupt)

if __name__ == "__main__":
    unittest.main(verbosity=2)
