# Push 1 ROW1 / ROW2 color semantics

This guide records the LED roles used by the assembled PUSHdriver modes. It is
derived from the pinned DrivenByMoss 19.2.2 sources, PUSHdriver's source
assembly patches and the physical Push 1 output split. No synthetic RGB values
are introduced.

## Physical and protocol split

- **ROW1** is the upper bank nearest the LCD, row index 0
  (ButtonID.ROW1_*). It uses the Push 1 static button/CC palette.
- **ROW2** is the lower bank, row index 1 (ButtonID.ROW2_*). It uses the Push 1
  RGB action palette.
- Never send PUSH1_COLOR2_* RGB/SysEx palette IDs through a static ROW1 CC path.
  The historical Device row regression swapped the selector/action roles and
  mixed these output protocols. The assembled DeviceParamsMode now keeps them
  separate.

## Semantic color vocabulary

| Meaning | ROW1 static palette | ROW2 RGB palette | Meaning in the controller |
|---|---|---|---|
| Empty / unavailable | Black / off | Black / off | No item, no device or unsupported capability |
| Available selector | Low yellow or green | Green low/high | Valid choice that is not selected |
| Selected selector | High orange or yellow | High color for the selected state | Current view, page, root or quantization |
| Enabled device | Static on/off | Green high/low | Device enabled/disabled |
| Parameter section | Static selector state | Blue high/low | Parameter section visible/hidden |
| Expanded device | Static selector state | Magenta high/low | Device expanded/collapsed |
| Chains mode | Static selector state | Amber high/low | Device Chains mode active/inactive |
| Device/page context | Static selector state | Yellow high/low | Device selector versus parameter-page selector |
| Pin state | Not used for RGB-only state | Red high/low | Device pinned/unpinned; black if unsupported |
| Device window | Not used for RGB-only state | Orchid high/low | Device window open/closed |
| Neutral / informational | Static on/off | White | Navigation/info action without a binary state |

For the Device action row, high/low is the on/off state of the same action.
Different hues separate independent functions, so the user can recognize the
action family without reading the LCD. Black indicates no device or no
capability; white is reserved for the neutral information action.

## Audited menu and mode contexts

| Context | ROW1 role | ROW2 role | LED policy |
|---|---|---|---|
| Note View Select | Sequence views | Play views and tools | Available low green; active view medium yellow; unused positions off |
| Session View Select | Session / flipped / scene view choices | Markers and Clips actions | Active choice high; available choices on; inactive/empty positions off |
| Scales | Upper root-note choices | Lower root-note choices | Current root highlighted; other valid roots remain selectable |
| Fixed Length | Create Clip choices | New Clip length choices | Current clip length highlighted on ROW2 |
| Quantize | Groove shortcut | Record-quantization grid and note-length toggle | Current quantization/toggle state highlighted on its owning row |
| Add Track | Instrument favorites | Audio and Effect favorites | Instrument uses static yellow; Audio/Effect use distinct RGB green/amber families |
| Device Parameters | Device or parameter-page selectors | Enable, section, expand, chains, device/page, pin, window and info | ROW1 static orange/yellow/off; ROW2 green/blue/magenta/amber/yellow/red/orchid/white |
| Device Chains | Slot-chain selectors | Inherited Device action row | ROW1 static low yellow for existing chains, black for empty slots |
| Device Browser | Filter-column navigation and preview | Filter/result item selection | ROW1 static on/off with orange preview state; ROW2 active item indication |

## Regression contract

scripts/check_push1_menu_row_contract.py verifies LCD-half/button-row
alignment, the Device static-versus-RGB palette split and action-to-color
mapping, Device Chains selectors, Browser row ownership, the menu row roles. It runs from
scripts/run_virtual_push1.py before assembly, build and runtime tests.

The virtual bench is controller-side evidence. Final LED readability,
Bitwig Studio 4.3.10 scheduling and Push 1 hardware behavior still require the
manual qualification checklist.


## Ribbon / Touchstrip context menu (Push 1)

The Ribbon menu is the deliberate exception to the general menu-row layouts
above: the LCD's upper choices (CC quick-select and Note Repeat) are selected
with physical ROW1; the LCD's lower Function choices are selected with
physical ROW2. The display text and its order are unchanged.

- ROW1 CC quick-select: static orange low/high (selected = high).
- ROW1 Note Repeat Off/Period/Length: static red low/high (selected = high).
- ROW2 Function choices: RGB green/white (available = green, selected = white). The selected white is limited to the single active Function; the other positions use the standard green palette, not a boosted brightness mode.
- Empty positions remain off.
- Push 2 keeps its upstream row mapping and color behavior.

This mapping uses the existing Push 1 static and RGB color registrations; it
does not send RGB palette identifiers through the static ROW1 CC protocol.


## Conservative brightness policy

PUSHdriver does not send a global Push 1 brightness command, does not alter USB power limits and does not apply any synthetic LED gain. For Note View Select, available choices use the Push 1 low-green static level and the active choice uses medium-yellow; this avoids lighting every available option at the high level. For stateful RGB action rows, high palette levels are reserved for active/on states while inactive states use their low variants. This is a visual-state policy, not a claim about measured current draw or optical luminance.
