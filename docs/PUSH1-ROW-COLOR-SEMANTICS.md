# Push 1 ROW1 / ROW2 color semantics

This guide records the LED roles used by the assembled PUSHdriver modes. It is
based on the pinned DrivenByMoss 19.2.2 Push implementation, the project-owned
source-assembly patches, the Push 1 output split and the menu-row regression
guard. It does not invent new RGB values: every color is an existing Push 1
hardware palette entry or an existing framework semantic color ID.

## Physical and protocol split

- **ROW1** is the upper bank nearest the LCD. It is addressed as row index 0
  (ButtonID.ROW1_*) and uses the Push 1 static button/CC color palette.
- **ROW2** is the lower bank. It is addressed as row index 1
  (ButtonID.ROW2_*) and supports the Push 1 RGB action palette.
- Do not pass PUSH1_COLOR2_* RGB/SysEx palette IDs to a static ROW1 CC path.
  This was the cause of the historical Device row regression; the assembled
  DeviceParamsMode now has an explicit static/RGB split.

## Semantic color vocabulary

| Meaning | ROW1 static palette | ROW2 RGB palette | When to use |
|---|---|---|---|
| Unavailable / empty | Black / off | Black / off | No item, no capability, unused menu slot |
| Available / selectable | Low yellow or green | Green low/high | Valid choice that is not currently selected |
| Selected / current | High orange or yellow | Orange / amber high | Current view, page, root, quantization or active choice |
| Enabled / active | Existing static on color | Green | Boolean action is enabled |
| Disabled / inactive | Existing static off/low color | Grey low | Action is disabled or not currently active |
| Toggle / alternate state | Static orange pair | Orange / amber | Active alternate mode, preview or enabled section |
| Pinned / open state | Not used for RGB-only state | Turquoise high; grey low otherwise | Pin and floating-window state |
| Neutral / informational | Static on/off | White | Navigation/info action without a binary active state |

The distinction is semantic, not decorative: selected state must be brighter or
more distinctive than an available choice; unavailable controls are dark; and
ROW2 action colors distinguish enabled, unavailable, toggled, pinned/open and
neutral actions.

## Audited menu and mode contexts

| Context | ROW1 role | ROW2 role | LED policy |
|---|---|---|---|
| Note View Select | Sequence views | Play views and tools | Available green; active view dim yellow; unused positions off |
| Session View Select | Session / flipped / scene view choices | Markers and Clips actions | Active choice high; available choices on; inactive/empty positions off |
| Scales | Upper root-note choices | Lower root-note choices | Current root highlighted; other valid roots remain selectable |
| Fixed Length | Create Clip choices | New Clip length choices | Current clip length is highlighted on ROW2 |
| Quantize | Groove shortcut | Record-quantization grid and note-length toggle | Current quantization/toggle state highlighted on its owning row |
| Add Track | Instrument favorites | Audio and Effect favorites | Instrument uses static yellow; Audio/Effect use distinct RGB green/orange families |
| Device Parameters | Device or parameter-page selectors | Device actions (enable, section, expand, chains, device/page, pin, window, info) | ROW1 static orange/yellow/off; ROW2 green/grey/orange/turquoise/white by action state |
| Device Browser | Filter-column navigation and preview | Filter/result item selection | ROW1 static on/off with orange preview state; ROW2 RGB-row active indication |

## Arrangement editing

Arrangement note editing is a context of the existing Note/Sequencer/Drum
views, not a new menu-row mode. **Shift+CLIP** toggles the selected Arranger
note clip versus the Launcher cursor clip. The command refuses to enter
Arranger mode without an existing selected note clip on a note-capable track,
then refreshes the active view and announces the new context. This keeps the
same pad/LED ownership and avoids a competing arrangement sequencer.

## Regression contract

scripts/check_push1_menu_row_contract.py verifies LCD-half/button-row
alignment, the static-versus-RGB Device palette split, Device Chains selectors, Browser row ownership,
the menu color roles above, and the Push 1 Shift+CLIP Arranger guard. It runs
from scripts/run_virtual_push1.py before assembly/build/runtime tests.
The virtual bench remains controller-side evidence; final LED readability,
Bitwig 4.3.10 scheduling and Push 1 hardware behavior still require the
manual qualification checklist.
