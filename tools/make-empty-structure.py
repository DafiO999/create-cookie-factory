"""Writes an empty 12x7x7 structure template used by the GameTests.

Usage: python3 tools/make-empty-structure.py <output.nbt>
"""
import gzip
import struct
import sys

DATA_VERSION = 3955  # Minecraft 1.21.1


def name(s):
    b = s.encode()
    return struct.pack(">H", len(b)) + b


def tag_int(key, v):
    return b"\x03" + name(key) + struct.pack(">i", v)


def tag_string(key, v):
    return b"\x08" + name(key) + name(v)


def tag_list(key, elem_type, items):
    return b"\x09" + name(key) + struct.pack(">bi", elem_type, len(items)) + b"".join(items)


def compound_payload(*entries):
    return b"".join(entries) + b"\x00"


root = b"\x0a" + name("") + compound_payload(
    tag_int("DataVersion", DATA_VERSION),
    tag_list("size", 3, [struct.pack(">i", v) for v in (12, 7, 7)]),
    tag_list("palette", 10, [compound_payload(tag_string("Name", "minecraft:air"))]),
    tag_list("blocks", 0, []),
    tag_list("entities", 0, []),
)

with gzip.open(sys.argv[1], "wb") as f:
    f.write(root)
