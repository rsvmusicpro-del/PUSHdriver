"""Minimal structural validation for Java class-file headers."""

import struct


JAVA_CLASS_MAGIC = b"\xca\xfe\xba\xbe"
MIN_CLASS_MAJOR = 45


def validate_classfile_header(data: bytes, entry_name: str, *, max_major: int = 61) -> int:
    """Validate the class-file magic, complete header and supported JVM major.

    A class file starts with magic, minor/major version and constant-pool count.
    The minimum complete header is therefore ten bytes. This check is deliberately
    limited to the fixed header; the JVM tools remain responsible for full parsing.
    """
    if len(data) < 10:
        raise ValueError(f"{entry_name}: truncated class file header ({len(data)} bytes; need at least 10)")
    if data[:4] != JAVA_CLASS_MAGIC:
        raise ValueError(f"{entry_name}: invalid Java class-file magic")
    minor, major, constant_pool_count = struct.unpack(">HHH", data[4:10])
    if not MIN_CLASS_MAJOR <= major <= max_major:
        raise ValueError(
            f"{entry_name}: unsupported class-file version {major}.{minor} "
            f"(supported major range {MIN_CLASS_MAJOR}..{max_major})"
        )
    if constant_pool_count < 1:
        raise ValueError(f"{entry_name}: invalid constant-pool count {constant_pool_count}")
    return major
