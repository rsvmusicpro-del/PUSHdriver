"""Regression tests for the one-command virtual bench orchestration."""
from types import SimpleNamespace
import sys
import unittest
from unittest.mock import patch

from scripts import run_virtual_push1


class VirtualPush1RunnerTest(unittest.TestCase):
    def test_runs_every_repository_quality_guard_before_build_and_runtime(self):
        commands = []

        with (
            patch.object(sys, "argv", ["run_virtual_push1.py"]),
            patch.object(run_virtual_push1.shutil, "which", return_value="/usr/bin/tool"),
            patch.object(
                run_virtual_push1.subprocess,
                "run",
                return_value=SimpleNamespace(stderr='openjdk version "17.0.13"\n', stdout=""),
            ),
            patch.object(run_virtual_push1, "run", side_effect=commands.append),
        ):
            self.assertEqual(0, run_virtual_push1.main())

        expected = [
            [sys.executable, "scripts/check_push1_led_safety.py"],
            [sys.executable, "-m", "unittest", "discover", "-s", "tests/python", "-v"],
            [sys.executable, "scripts/prepare_push1.py"],
            [sys.executable, "scripts/check_push1_color_palette.py"],
            [sys.executable, "scripts/check_source_ownership.py"],
            [sys.executable, "scripts/check_engine_architecture.py"],
            [sys.executable, "scripts/check_push1_menu_row_contract.py"],
            [sys.executable, "scripts/verify_push1_assembly_reproducible.py"],
            ["mvn", "--batch-mode", "--no-transfer-progress", "clean", "package"],
            [sys.executable, "scripts/verify_push1.py"],
        ]
        self.assertEqual(expected, commands[:len(expected)])
        self.assertEqual(
            [sys.executable, "scripts/test_push1_extension.py"],
            commands[len(expected)],
        )


if __name__ == "__main__":
    unittest.main()
