#!/usr/bin/env python3
"""Independent struct/reflected-polynomial and standard-library HMAC oracle."""
import argparse
import binascii
import hashlib
import hmac
import json
from pathlib import Path
import secrets
import struct
import subprocess

PROFILE = "G02-WIRE-1.0-LAB"
LAYOUT = struct.Struct("<2sBBBBHI16sQQqHH16s")


def reflect_modbus(data):
    # Polynomial division, with bits ingested in the reflection order.
    register = 0xffff
    for octet in data:
        for index in range(8):
            feedback = (register & 1) ^ ((octet >> index) & 1)
            register >>= 1
            if feedback:
                register ^= 0xa001
    return register


def source(size, key, seq=0x8000000000000000, direction=1):
    payload = bytes((i * 29) % 256 for i in range(size - 106))
    fields = (b"\xaa\x55", 1, 0, 17 if key else 1, 0, size,
              0xffffffff if key else 1, b"\x01" + bytes(15) if key else bytes(16),
              3 if key else 0, seq if key else 0, -1, len(payload), 7 if key else 0,
              b"\x02" + bytes(15) if key else bytes(16))
    head = LAYOUT.pack(*fields) + payload
    crc = reflect_modbus(head)
    prefix = head + struct.pack("<H", crc)
    auth_input = b"VWCP-FRAME-V1" + bytes([direction]) + prefix if key else b""
    return head, prefix + (hmac.digest(key, auth_input, hashlib.sha256) if key else bytes(32)), auth_input


def printable_frame(wire):
    _, major, minor, kind, flags, length, tx, board, epoch, seq, time, n, version, _ = LAYOUT.unpack_from(wire)
    crc, = struct.unpack_from("<H", wire, len(wire) - 34)
    return (f"{major} {minor} {kind} {flags} {length} {tx:08x} {board.hex()} {epoch:016x} "
            f"{seq:016x} {time % (1 << 64):016x} {n} {version} {crc:04x}\n").encode()


def candidate():
    source_bytes, _, _ = source(110, None)
    source_bytes = source_bytes[:72] + bytes(4)
    hello = source_bytes + struct.pack("<H", reflect_modbus(source_bytes)) + bytes(32)
    invalid = [hello[:76] + b"\xf6" + hello[77:], hello[:6] + b"\x69\x00" + hello[8:],
               hello[:6] + b"\x01\x10" + hello[8:]]
    assert hello[76:78] == bytes.fromhex("f75f")
    return [
        {
            "id": name,
            "profile": PROFILE,
            "approval": "CANDIDATE / NOT APPROVED / NOT H GOLDEN",
            "version": "1.0",
            "original_input": {"source_hex": wire[:76].hex()},
            "frame_hex": wire.hex(),
            "fields": printable_frame(wire).decode().split() if error is None else None,
            "computed_crc": f"{reflect_modbus(wire[:76]):04x}",
            "embedded_crc": f"{int.from_bytes(wire[76:78], 'little'):04x}",
            "direction": 1,
            "authentication_input": "",
            "authentication": "restricted bootstrap" if error is None else "not evaluated",
            "error": error,
            "initial_state": "unidentified",
            "expected_state": "negotiation only" if error is None else "unidentified",
            "allow_persist": False,
            "allow_release": False,
        }
        for name, wire, error in zip(("V01", "V02", "V03-low", "V03-high"), [hello] + invalid,
                                     (None, "CRC", "LENGTH", "LENGTH"), strict=True)
    ]


def run(command, operation, direction, wire, key=None):
    return subprocess.run([*command, operation, str(direction)],
                          input=(b"\x01" + key if key else b"\x00") + wire,
                          stdout=subprocess.PIPE, check=False, timeout=20)


def assert_rejected(commands, wire, key, direction=1):
    for command in commands:
        assert run(command, "decode", direction, wire, key).returncode == 1


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--generate", action="store_true")
    parser.add_argument("--bench", action="store_true")
    parser.add_argument("--c", type=Path)
    parser.add_argument("--java", default="java")
    args = parser.parse_args()
    root = Path(__file__).resolve().parents[1]
    vector_file = root / "vectors/bootstrap-v1.json"
    vectors = candidate()
    if args.generate:
        vector_file.write_text(json.dumps(vectors, indent=2) + "\n", encoding="utf-8")
        return
    assert args.c and vector_file.is_file()
    assert json.loads(vector_file.read_text(encoding="utf-8")) == vectors
    assert reflect_modbus(b"123456789") == 0x4b37
    assert binascii.crc_hqx(b"123456789", 0xffff) == 0x29b1
    java = [args.java, "-cp", str(root / "target/classes"), "lab.vwcp.Reference"]
    c = [str(args.c.resolve())]
    commands = [java, c]
    key = secrets.token_bytes(32)
    if args.bench:
        head, _, _ = source(4096, key)
        result = run(c, "bench", 1, head, key)
        result.check_returncode()
        print(result.stdout.decode(), end="")
        return
    for size in (106, 256, 512, 1024, 4096):
        for seq in (1, 2**63 - 1, 2**63, 2**64 - 2):
            head, expected, _ = source(size, key, seq)
            j, native = [run(command, "encode", 1, head, key) for command in commands]
            assert j.returncode == native.returncode == 0
            assert j.stdout == native.stdout == expected
            assert run(java, "decode", 1, native.stdout, key).stdout == printable_frame(expected)
            assert run(c, "decode", 1, j.stdout, key).stdout == printable_frame(expected)
    for vector in vectors:
        wire = bytes.fromhex(vector["frame_hex"])
        if vector["error"]:
            assert_rejected(commands, wire, None)
        else:
            for command in commands:
                assert run(command, "encode", 1, wire[:-34]).stdout == wire
                assert run(command, "decode", 1, wire).stdout == printable_frame(wire)
    _, frame, _ = source(256, key)
    for offset in (0, 6, 52, 75, 222, 223, 224, 255):
        altered = bytearray(frame)
        altered[offset] ^= 1
        assert_rejected(commands, altered, key)
    assert_rejected(commands, frame, key, 2)
    assert_rejected(commands, frame[:72], key)
    assert_rejected(commands, frame[:220], key)
    assert_rejected(commands, frame[:223], key)
    assert_rejected(commands, frame[:240], key)
    assert_rejected(commands, frame + bytes(4097 - len(frame)), key)
    assert_rejected(commands, source(256, key, seq=0)[1], key)
    assert_rejected(commands, source(256, key, seq=2**64 - 1)[1], key)
    print("20 authenticated length/sequence groups and 1 bootstrap group; 19 rejected vectors; two standard CRC checks")
    for frame_size in (256, 512, 1024, 4096):
        print(frame_size, "BLE", [(m, -(-frame_size // (m - 15))) for m in (23, 64, 128, 185, 247, 517)],
              "RS485 ms", round(frame_size * 10000 / 115200, 3))


if __name__ == "__main__":
    main()
