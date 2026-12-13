import sys
from pathlib import Path
import unittest

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / "scripts"))

from check_push1_led_brightness_contract import validate


SETUP = """
if (this.configuration.isPush2 ())
{
    this.configuration.addSettingObserver (PushConfiguration.LED_BRIGHTNESS, surface::sendLEDBrightness);
}
else
{
    this.configuration.addSettingObserver (PushConfiguration.VELOCITY_CURVE, surface::sendPadSensitivity);
}
"""
SURFACE = """
public void sendLEDBrightness ()
{
    final int brightness = this.configuration.getLedBrightness () * 127 / 100;
    this.sendPush2SysEx (new int []
    {
        6,
        brightness
    });
}
public void sendPush2SysEx (final int [] parameters)
{
    this.output.sendSysex ("F0 00 21 1D 01 01 " + StringUtils.toHexStr (parameters) + "F7");
}
"""
COLORS = """
public static final int PUSH1_COLOR_RED_LO                   = 1;
public static final int PUSH1_COLOR_RED_HI                   = 4;
public static final int PUSH1_COLOR_ORANGE_LO                = 7;
public static final int PUSH1_COLOR_ORANGE_HI                = 10;
public static final int PUSH1_COLOR_YELLOW_LO                = 13;
public static final int PUSH1_COLOR_YELLOW_MD                = 16;
public static final int PUSH1_COLOR_GREEN_LO                 = 19;
public static final int PUSH1_COLOR_GREEN_HI                 = 22;
public static final int PUSH1_COLOR2_GREEN_LO                = 23;
public static final int PUSH1_COLOR2_GREEN_HI                = 21;
protected static final int [] [] DEFAULT_PALETTE = {};
"""


class Push1LedOutputContractTests(unittest.TestCase):
    def test_global_brightness_observer_is_outside_push1_runtime_path(self):
        self.assertEqual(validate(SETUP, SURFACE, COLORS), [])

    def test_push1_branch_cannot_register_global_brightness(self):
        setup = SETUP.replace(
            "this.configuration.addSettingObserver (PushConfiguration.VELOCITY_CURVE, surface::sendPadSensitivity);",
            "this.configuration.addSettingObserver (PushConfiguration.LED_BRIGHTNESS, surface::sendLEDBrightness);",
        )
        self.assertTrue(any("Push 1 observer branch" in error for error in validate(setup, SURFACE, COLORS)))

    def test_unrelated_brightness_sysex_is_not_a_push1_command(self):
        surface = SURFACE.replace("this.sendPush2SysEx", "this.output.sendSysex")
        self.assertTrue(any("not a Push 1 command" in error for error in validate(SETUP, surface, COLORS)))

    def test_push1_static_palette_levels_are_explicit(self):
        colors = COLORS.replace("PUSH1_COLOR_GREEN_HI                 = 22", "PUSH1_COLOR_GREEN_HI                 = 19")
        self.assertTrue(any("PUSH1_COLOR_GREEN_HI" in error for error in validate(SETUP, SURFACE, colors)))


if __name__ == "__main__":
    unittest.main()
