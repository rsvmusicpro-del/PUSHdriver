# PUSHdriver mathematical and physical model

This is the working formula reference for the Push 1 / Bitwig Studio 4.3.10 / Extension API 17 / Java 17 target. Formulas below are either directly implemented in the project or inherited from the immutable DrivenByMoss 19.2.2 source pin `013620c1330cdcf896e96ef8fdc8a2123e4fce6a`. They are not permission to invent host or hardware behavior. Keep the original API units and test finite MIDI domains exhaustively where practical.

## MIDI numeric domains

### Seven-bit data

MIDI data bytes are in `[0,127]`. For a normalized 7-bit value (v):

$$
x = \frac{v}{127}, \qquad v = \operatorname{round}(127x)
$$

Use (v\in[0,127]); clamp or reject values outside the domain according to the receiving API contract. Pad Note On velocity is ([1,127]); polyphonic aftertouch is ([0,127]). A zero-velocity Note On may be treated as Note Off only where the relevant MIDI binding explicitly defines that behavior.

### Fourteen-bit pitch bend / ribbon

The MIDI pitch-bend data bytes are least-significant first:

$$
B = LSB + 128\,MSB,\quad LSB,MSB\in[0,127]
$$
$$
B\in[0,16383],\qquad B_{center}=8192
$$

The virtual Push 1 protocol test covers every one of the 16,384 representable values. The controller's 7-bit UI/Touchstrip paths often use the MSB `data2` as a coarse normalized value (u=data2/127); do not confuse that 7-bit control mapping with the full 14-bit pitch-bend value.

For the pinned Push Touchstrip Note Repeat mapping, with (N) available `Resolution` entries:

$$
i=\operatorname{round}\left(\frac{data2}{127}(N-1)\right),\quad
resolution=values[N-1-i]
$$

The reverse index is intentional: ribbon position 0 selects the last enum entry, and 127 selects the first. Verify the actual enum order before changing this behavior.

### Relative encoder (two's complement)

DrivenByMoss `TwosComplementValueChanger` decodes a 7-bit relative step (c) as:

$$
\Delta(c)=
\begin{cases}
c,&0\le c<64\\
c-128,&64\le c\le127
\end{cases}
$$

Encoding a signed step (s) is (c=s) for (s\ge0), otherwise (c=s+128). PUSHdriver's physical protocol regression exercises the Push 1 movement domain ([-63,63]) on all eleven encoders; zero emits no movement. Keep this hardware-tested domain distinct from the generic decoder's mathematical domain (which also represents (-64) at byte 64).

With step size (q) and sensitivity (a\in[-100,100]):

$$
change=\Delta(c)\,q\,R(a)
$$
$$
R(a)=
\begin{cases}
\max(0.1,(100+a)/100),&a<0\\
1+9a/100,&a\ge0
\end{cases}
$$

Thus sensitivity 0 gives multiplier 1, -100 gives 0.1 and +100 gives 10. The stepped variant rounds the change and guarantees a nonzero step for a nonzero signed result.

### 7-bit controller value and Bitwig value conversion

For the pinned `TwosComplementValueChanger`, where Bitwig/framework values use integer domain ([0,U-1]), (U>1):

$$
toDAW(v)=\left\lfloor\frac{v(U-1)}{127}\right\rfloor
$$
$$
toMIDI(x)=\min\left(\left\lfloor\frac{127x}{U-1}\right\rfloor,127\right)
$$
$$
toNormalized(x)=\min\left(\frac{x}{U-1},1\right),\qquad
fromNormalized(y)=\operatorname{round}(y(U-1))
$$

The integer conversions are quantized and are not exact inverses for every (U). Check endpoints, monotonicity and round-trip error; do not assume the framework's (U) or substitute a guessed Bitwig parameter range.

## Push 1 pad geometry

The hardware grid is 8 columns × 8 rows, with MIDI note 36 at bottom-left and 99 at top-right. Project coordinates are bottom-up:

$$
index=8\,row+column
$$
$$
note=36+index
$$
$$
column=index\bmod8,\qquad row=\lfloor index/8\rfloor
$$

Valid domains: note ([36,99]), index ([0,63]), column/row ([0,7]). Invalid inputs map to (-1) or fail closed. The Swing simulator's top-down screen placement reverses the row only as a presentation transform.

Poly step-grid mapping from physical bottom-up (y) to top-down clip row is:

$$
step=columns\,(rows-1-y)+x
$$

with (columns>0), (rows>0), (0\le x<columns), (0\le y<rows). Compute in 64-bit arithmetic and reject results above `Integer.MAX_VALUE`.

## Drum grid layouts and bank paging

The Push 1 physical matrix is addressed bottom-up with columns and rows in
`[0,7]`. For Drum64, the 8×8 surface is grouped into four 4×4 banks. Let
physical grid coordinate be \((x,y)\), where \(y=0\) is the bottom row:

$$
x_b=\left\lfloor\frac{x}{4}\right\rfloor,\quad
y_b=\left\lfloor\frac{y}{4}\right\rfloor
$$

$$
padIndex=16(2x_b+y_b)+4(y\bmod4)+(x\bmod4)
$$

This preserves the Push/DrivenByMoss block order: bottom-left 4×4, top-left
4×4, bottom-right 4×4, top-right 4×4. The inverse mapping for a bank index
\(p\in[0,63]\) is:

$$
block=\left\lfloor\frac{p}{16}\right\rfloor,\quad
local=p\bmod16,\quad
x=4\left\lfloor\frac{block}{2}\right\rfloor+(local\bmod4)
$$

$$
y=4(block\bmod2)+\left\lfloor\frac{local}{4}\right\rfloor
$$

The Drum64 octave/page selector does **not** move by 64 pads. It scrolls the
drum-pad bank by one 16-pad block per step. With octave/page state \(o\in[-2,1]\):

$$
offsetY=36+16o
$$

$$
midiNote=offsetY+padIndex,\quad
range=[offsetY,offsetY+63]
$$

The LCD range must use the same \(offsetY\) as the actual note map. Using
\(36+64o\) for the display would desynchronize the displayed range from the
16-pad bank scroll. This mismatch is covered by the Drum64 virtual regression.

Drum4 sequencer coordinates map two 4-row halves onto a 16-step page. For
physical \(x,y\in[0,7]\), the lane and step are:

$$
lane=drumOffset+(y\bmod4),\quad
step=8\left(1-\left\lfloor\frac{y}{4}\right\rfloor\right)+x
$$

Drum8 uses all eight rows as lanes and the eight columns as steps:

$$
lane=drumOffset+y,\quad step=x
$$

These are note-clip coordinates, not physical MIDI note numbers. Drum pad
playing, drum sequencer entry and Drum64 pad-bank browsing are distinct
workflows and must not share an assumed mapping.

The hybrid Drum view partitions the same matrix into three regions. For
\(x,y\in[0,7]\), with \(y=0\) at the bottom:

- Live pad region, \(x<4,y<4\):
  \(pad=4y+x\), \(midiNote=offsetY+selectedPad\).
- Loop/measure selector, \(x\ge4,y<4\):
  \(loopIndex=4(3-y)+(x-4)\).
- Sequencer region, \(y\ge4\):
  \(step=8(7-y)+x\), with the lane note equal to the selected drum pad.

The lower-right selector is not a second set of drum lanes, and the lower-left
pads are not step cells. Treating the hybrid view as a uniform 8×8 sequencer
would therefore write notes to the wrong lanes or change the wrong loop
parameter.


## Musical note and scale mapping

MIDI note number (n\in[0,127]) is a discrete semitone index. Equal-tempered frequency, when a feature actually needs acoustic frequency, is:

$$
f(n)=440\cdot2^{(n-69)/12}\;\text{Hz}
$$

This does not define the controller's scale layout. The pinned DrivenByMoss `Scales` / `ScaleGrid` / `KeyManager` implementation owns the actual active scale, root, layout, octave and row-to-note mapping. In the sequencer matrix path, for scale intervals (I[0..L-1]), starting note (m), scale degree offset (s), and row index (r\ge0):

$$
s_0=\operatorname{indexInScale}(m\bmod12)\quad(0\text{ if not found})
$$
$$
j=s_0+r,\quad octave=12\left\lfloor\frac{j}{L}\right\rfloor
$$
$$
note=keyOffset+I[j\bmod L]+12\left\lfloor\frac{m}{12}\right\rfloor+octave
$$

The result is invalid ((-1)) if outside MIDI ([0,127]). This describes the pinned generic sequencer matrix algorithm, not a replacement for the Push classic grid's configured `KeyManager.map(row)`. Poly root-class detection in the project is exactly:

$$
isRoot(n,root)\iff 0\le n<128\land0\le root<12\land
\operatorname{floorMod}(n,12)=root
$$

Never conflate MIDI note number, pitch class, scale degree and octave index.

## Sequencer time and quantization

The pinned `Resolution` enum expresses note/grid lengths in quarter-note beat units:

| Resolution | Beat value |
|---|---:|
| 1/4 | 1 |
| 1/4 triplet | 2/3 |
| 1/8 | 1/2 |
| 1/8 triplet | 1/3 |
| 1/16 | 1/4 |
| 1/16 triplet | 1/6 |
| 1/32 | 1/8 |
| 1/32 triplet | 1/12 |

For the Push classic long-press gesture, inclusive step duration is:

$
duration_{beats}=(endStep-startStep+1)\cdot resolution_{beats}
$

For the Push classic eight-column page, page duration must retain the
fractional quarter-note beat value:

$
pageBeats=8\cdot resolution_{beats}
$

For two selected page indicators \(p_1,p_2\), both inclusive:

$
loopStart=\min(p_1,p_2)\cdot pageBeats
$
$
loopLength=(|p_2-p_1|+1)\cdot pageBeats
$

Do not floor \(pageBeats\) to an integer. The eight supported resolutions
produce page durations \(8,16/3,4,8/3,2,4/3,1,2/3\) beats respectively;
in particular, 1/32 triplet is a valid 2/3-beat page, not a zero-length page.
Bitwig's note clip stores loop boundaries as beat-valued doubles, so retaining
the fraction does not require inventing a tick resolution.

The hybrid Push 1 Drum view has a 32-step sequencer page (four rows by
eight columns), so its loop-page duration is \(32\cdot resolution_{beats}\).
It must use the same fractional beat arithmetic; flooring its triplet pages
would shorten the loop independently of the visible step grid.

A page indicator represents the intersection of its page interval with the
half-open loop interval \([loopStart,loopEnd)\). Therefore the first visible
loop page is \(\lfloor loopStart/pageBeats\rfloor\), and the exclusive final
page is \(\lceil loopEnd/pageBeats\rceil\). A loop beginning or ending
inside a page must light that partially intersected page.

The current playhead page is integer division:

$$
page=\left\lfloor\frac{currentStep}{stepsPerPage}\right\rfloor
$$
$$
visibleColumn=currentStep-editPage\cdot stepsPerPage
$$

Only treat the playhead as visible when (stepsPerPage>0) and (0\le visibleColumn<stepsPerPage). Bitwig's `INoteClip`/API owns the beat-based note duration contract. Do not invent a fixed PPQ tick count or cache a competing transport clock.

For tempo (T\) in quarter-note beats per minute and duration (b\) in beats:

$$
seconds=\frac{60b}{T},\qquad milliseconds=\frac{60000b}{T}
$$

For a time signature (N/D), bar length in quarter-note beats is (N\cdot4/D). Use these conversions only when the input tempo and beat units are known; guard (T\le0). Any conversion to ticks requires the actual host/API tick resolution, not an assumed constant. Long-run quantization must be checked for cumulative drift and rounding policy.

## LCD geometry and SysEx

The physical display contract is four rows × 68 characters, formed by four side-by-side 17-character modules. Eight logical cells per row alternate widths 9 and 8:

$$
cellWidth(c)=
\begin{cases}9,&c\bmod2=0\\8,&c\bmod2=1\end{cases}
$$
$$
cellStart(c)=8c+\left\lceil\frac c2\right\rceil
=c\cdot8+\frac{c+1}{2}\;\text{(integer division)}
$$
$$
cellIndex(row,c)=8\,row+c
$$
$$
module(column)=\left\lfloor\frac{column}{17}\right\rfloor,\quad
moduleColumn=column\bmod17,\quad
globalColumn=17\,module+moduleColumn
$$

The physical LCD row SysEx frame is:

`F0 47 7F 15 (18+row) 00 45 00 [68 data bytes] F7`

That is 8 header bytes + 68 seven-bit character bytes + 1 terminator = 77 bytes. Rows are 0–3, selectors are `18`–`1B`, data bytes are 0–127. Preserve Push-specific glyph values as raw seven-bit character codes. Eight custom glyphs are 5×8 dot matrices; this is glyph geometry, not a measurement of the glass or pixel pitch. Physical panel dimensions, spacing, electrical pressure response and sensor calibration are not established by this project's sources.

## RGB values and parameter-display bars

The virtual RGB protocol uses 4-bit channel components (c\in[0,15]) expanded to 8-bit test values by:

$$
c_8=17c
$$

This is an exact nibble replication for the virtual protocol model, not a measured LED brightness or colorimetry curve.

For an eight-cell parameter bar with maximum (M>0), bounded value (v'=clamp(v,0,M)), and sixteen half-cell units:

$$
h=clamp_{[0,16]}\left(\operatorname{round}\left(16\frac{v'}{M}\right)\right)
$$

Each two half-units fill one cell; an odd remainder draws one half-cell. A non-positive maximum renders empty.

For the eight-cell center-out pan visualization, the formatter uses doubled coordinates to avoid left/right bias for odd maxima:

$$
d=|2p'-M|,\quad p'=clamp(p,0,M)
$$
$$
halfSteps=\min\left(16,\left\lfloor\frac{16d}{2M}\right\rfloor\right)
=\min\left(16,\left\lfloor\frac{8d}{M}\right\rfloor\right)
$$

If (d\le1), the center is blank. The left/right orientation is determined by (2p'<M). Endpoint handling deliberately fills the outer four cells when (p'\le1) or (p'\ge M-1). These are display encodings only; they do not calibrate or alter Bitwig's pan value.

## Verification invariants

- Exhaust all 64 pad notes and coordinate round trips.
- Exhaust all 128 values for 7-bit data, all 16,384 pitch-bend positions and all eleven encoders over the Push 1 signed step domain.
- Verify 7-bit/DAW endpoint mappings and monotonicity for each actual configured upper bound; quantify unavoidable round-trip quantization.
- Check every scale layout's note range against the pinned source and independent musical oracle; test root, octave, scale boundaries and out-of-range notes.
- Test each resolution value, inclusive duration boundaries, first/last page, and long-run tempo conversion without accumulated rounding drift.
- Verify all 4×68 LCD coordinates, all 8 logical cells, module boundaries, row selectors, seven-bit payload and 77-byte framing.
- Exhaust RGB addresses and nibble values; keep virtual RGB expansion distinct from physical brightness/color calibration.
- For every formula change, test zero/min/max/midpoint, boundary-adjacent values, invalid inputs, overflow and the documented rounding policy.

## Source anchors

- PUSHdriver: `Push1PadGrid`, `Push1DisplayLayout`, `Push1DisplayProtocol`, `Push1DisplayValueFormatter`, `SequencerView`, `PolySequencerEngine`, `VirtualPush1ProtocolExhaustiveTest`.
- Pinned upstream: `framework/controller/valuechanger/TwosComplementValueChanger`, `framework/utils/KeyManager`, `framework/scale/Scales`, `framework/daw/constants/Resolution`, `controller/ableton/push/command/pitchbend/TouchstripCommand`.
- Immutable upstream revision: `013620c1330cdcf896e96ef8fdc8a2123e4fce6a`.

Do not claim a formula is the physical Push sensor's force/pressure law unless an authoritative hardware calibration source is added. The software contract currently defines MIDI values and logical geometry, not analog sensor transfer functions.


## Push 1 Chords 2 voicing inversion

Chords 2 reuses the exact chord-tone interval sets from the pinned upstream AbstractChordView and the active scale calculation from Scales.getChord. It does not add chromatic notes or replace the project's scale/key state.

For each mapped pad root r in [0,127], the root mapping is:

[
r' = egin{cases}
r+12,&0\le r\le115\\
r,&116\le r\le127
end{cases}
]

The existing additional chord tones are left unchanged. Since adding 12 preserves pitch class, Scales.getChord continues to resolve the same active-scale degrees and chord-tone set. The result places the root above the other chord tones (a root-on-top voicing) without changing the chord's pitch classes. The upper MIDI boundary is fail-safe: roots above 115 are not shifted, so no generated root exceeds MIDI note 127. Delete-row handling uses the unshifted scale matrix so the edit target remains the original note row.

The richer chord qualities are those already defined by the upstream Chords grid (including sixth, major seventh, ninth and eleventh variants); Chords 2 changes voicing, not the underlying chord-quality vocabulary. A separate physical Push 1 / live Bitwig audition is still required to qualify the musical feel.


## Chords 2 voicing correctness correction

The mapped pad root is raised by 12 semitones only when `r <= 115`; the chord extension tones must still be generated from the original, unshifted scale-mapped root. Using `Scales.getChord(r + 12, intervals)` transposes every extension by an octave and is not a root-on-top inversion. The assembly pipeline now adds a protected root-selection hook to the upstream `AbstractChordView`; Chords 2 supplies the original matrix value for extension generation while the normal key mapping plays the raised root. This keeps upstream interval sets, velocity handling, MIDI routing and scene behavior intact. Roots above 115 remain unshifted to stay within MIDI 0–127.
