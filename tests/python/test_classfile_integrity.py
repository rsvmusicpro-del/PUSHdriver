"""Regression tests for malformed and incompatible packaged Java classes."""

import struct
import unittest

from scripts.classfile_integrity import validate_classfile_header


def class_header(major: int = 61, minor: int = 0, pool_count: int = 1) -> bytes:
    return b"\xca\xfe\xba\xbe" + struct.pack(">HHH", minor, major, pool_count)


class ClassFileIntegrityTests(unittest.TestCase):
    def test_accepts_java_17_class_header(self):
        self.assertEqual(61, validate_classfile_header(class_header(), "PushController.class"))

    def test_accepts_older_valid_class_version(self):
        self.assertEqual(45, validate_classfile_header(class_header(major=45), "Legacy.class"))

    def test_rejects_truncated_header(self):
        with self.assertRaisesRegex(ValueError, "truncated class file header"):
            validate_classfile_header(b"\xca\xfe\xba\xbe\x00\x00\x00\x3d\x00", "Broken.class")

    def test_rejects_invalid_magic(self):
        with self.assertRaisesRegex(ValueError, "invalid Java class-file magic"):
            validate_classfile_header(b"NOPE" + class_header()[4:], "NotJava.class")

    def test_rejects_future_jvm_bytecode(self):
        with self.assertRaisesRegex(ValueError, "unsupported class-file version 62.0"):
            validate_classfile_header(class_header(major=62), "TooNew.class")

    def test_rejects_invalid_constant_pool_count(self):
        with self.assertRaisesRegex(ValueError, "invalid constant-pool count 0"):
            validate_classfile_header(class_header(pool_count=0), "EmptyPool.class")


if __name__ == "__main__":
    unittest.main()
