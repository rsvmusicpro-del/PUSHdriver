from pathlib import Path
import unittest

ROOT = Path(__file__).resolve().parents[2]
COMMANDS = (
    ROOT / "overrides/java/de/mossgrabers/controller/ableton/push/command/trigger/PageLeftCommand.java",
    ROOT / "overrides/java/de/mossgrabers/controller/ableton/push/command/trigger/PageRightCommand.java",
)

class SessionPageNavigationContractTests(unittest.TestCase):
    def test_in_out_and_arrow_navigation_share_session_view_detection(self):
        for command in COMMANDS:
            with self.subTest(command=command.name):
                source = command.read_text(encoding="utf-8")
                self.assertIn(
                    "Views.isSessionView (viewManager.getActiveID ())",
                    source,
                    "In/Out page navigation must recognize every Session view alias, "
                    "matching PushCursorCommand's horizontal track-navigation contract",
                )
                self.assertNotIn(
                    "viewManager.isActive (Views.SESSION)",
                    source,
                    "Exact-ID matching can diverge from the shared Session-view predicate",
                )

if __name__ == "__main__":
    unittest.main()
