"""Validation tests for replayable deterministic fuzz seeds."""
import argparse
import unittest

from scripts.run_virtual_push1 import parse_fuzz_seed


class FuzzSeedTest(unittest.TestCase):
    def test_accepts_decimal_and_hexadecimal_signed_long_values(self):
        cases = {
            "0": 0,
            "12345": 12345,
            "-12345": -12345,
            "0x10": 16,
            "0Xff": 255,
            "-0x8000000000000000": -(1 << 63),
            "0x7fffffffffffffff": (1 << 63) - 1,
        }
        for source, expected in cases.items():
            with self.subTest(source=source):
                self.assertEqual(expected, parse_fuzz_seed(source))

    def test_rejects_malformed_or_out_of_range_values(self):
        for source in ("", "abc", "0x", "0xGG", "1.5", "1e3", "08x",
                       str(1 << 63), str(-(1 << 63) - 1), "0x8000000000000000"):
            with self.subTest(source=source):
                with self.assertRaises(argparse.ArgumentTypeError):
                    parse_fuzz_seed(source)


if __name__ == "__main__":
    unittest.main()
