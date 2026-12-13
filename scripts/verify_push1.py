#!/usr/bin/env python3
"""Fail the build if the package contains anything outside the Push 1 scope."""
from pathlib import Path
import os
import re
import subprocess
from zipfile import ZipFile

from classfile_integrity import validate_classfile_header

jar = Path("target/PUSHdriver-19.2.2.jar")
if not jar.is_file() or jar.stat().st_size == 0:
    raise SystemExit("PUSHdriver JAR is missing or empty")

pom = Path("pom.xml").read_text()
if not re.search(r"<artifactId>extension-api</artifactId>\s*<version>17</version>", pom):
    raise SystemExit("Build is not pinned to Bitwig Extension API 17")

with ZipFile(jar) as archive:
    entries = archive.namelist()
    if len(entries) != len(set(entries)):
        raise SystemExit("The extension archive contains duplicate ZIP entries")
    classes = [p for p in entries if p.endswith(".class")]
    invalid_classes = []
    for path in classes:
        try:
            validate_classfile_header(archive.read(path), path, max_major=61)
        except ValueError as error:
            invalid_classes.append(str(error))
    if invalid_classes:
        raise SystemExit("Invalid Java class files in extension package:\n" + "\n".join(invalid_classes))
    bitwig_classes = sorted(p for p in classes if p.startswith("de/mossgrabers/bitwig/controller/"))
    expected = ["de/mossgrabers/bitwig/controller/ableton/push/Push1ControllerExtensionDefinition.class"]
    if bitwig_classes != expected:
        raise SystemExit(f"Unexpected Bitwig controller entry points: {bitwig_classes}")

    # Every Java source assembled by prepare_push1.py must produce a class in the
    # extension. This prevents silent source omissions across shared framework,
    # Bitwig adapters, Push views, modes, commands and controller implementations.
    source_root = Path("src/main/java")
    missing_sources = []
    for source in sorted(source_root.rglob("*.java")):
        relative = source.relative_to(source_root).with_suffix(".class").as_posix()
        if relative not in entries:
            missing_sources.append((source.as_posix(), relative))
    if missing_sources:
        raise SystemExit(f"Java sources missing from the compiled extension: {missing_sources}")

    required_push1_classes = (
        "de/mossgrabers/controller/ableton/push/controller/Push1Display.class",
        "de/mossgrabers/controller/ableton/push/controller/Push1DisplayLayout.class",
        "de/mossgrabers/controller/ableton/push/controller/Push1DisplayGlyphs.class",
        "de/mossgrabers/controller/ableton/push/controller/PushColorManager.class",
        "de/mossgrabers/controller/ableton/push/controller/PushControlSurface.class",
        "de/mossgrabers/controller/ableton/push/PushControllerSetup.class",
        "de/mossgrabers/controller/ableton/push/PushConfiguration.class",
        "de/mossgrabers/controller/ableton/push/view/SessionView.class",
        "de/mossgrabers/framework/view/sequencer/ClipLengthView.class",
        "de/mossgrabers/controller/ableton/push/view/PlayView.class",
        "de/mossgrabers/controller/ableton/push/view/PianoView.class",
        "de/mossgrabers/controller/ableton/push/view/ChordsView.class",
        "de/mossgrabers/controller/ableton/push/view/Drum4View.class",
        "de/mossgrabers/controller/ableton/push/view/Drum8View.class",
        "de/mossgrabers/controller/ableton/push/view/Drum64View.class",
        "de/mossgrabers/controller/ableton/push/view/SequencerView.class",
        "de/mossgrabers/controller/ableton/push/view/PolySequencerView.class",
        "de/mossgrabers/controller/ableton/push/view/RaindropsView.class",
        "de/mossgrabers/framework/view/sequencer/AbstractRaindropsView.class",
        "de/mossgrabers/controller/ableton/push/mode/device/DeviceBrowserMode.class",
        "de/mossgrabers/controller/ableton/push/mode/device/DeviceParamsMode.class",
        "de/mossgrabers/controller/ableton/push/mode/ScalesMode.class",
        "de/mossgrabers/controller/ableton/push/mode/NoteRepeatMode.class",
    )
    note_repeat_source = Path("src/main/java/de/mossgrabers/controller/ableton/push/mode/NoteRepeatMode.java").read_text()
    button_color_start = note_repeat_source.index("public int getButtonColor")
    button_color_end = note_repeat_source.index("public void updateDisplay1", button_color_start)
    button_color_source = note_repeat_source[button_color_start:button_color_end]
    if "this.refreshNoteRepeat ();" in button_color_source or "if (this.noteRepeat == null)" not in button_color_source:
        raise SystemExit("NoteRepeat LED rendering must use the cached optional service without querying MIDI input")
    display_start = note_repeat_source.index("public void updateDisplay1")
    display_source = note_repeat_source[display_start:]
    if "this.refreshNoteRepeat ();" in display_source:
        raise SystemExit("NoteRepeat display refresh must not query the optional MIDI service")

    missing = [path for path in required_push1_classes if path not in entries]
    if missing:
        raise SystemExit(f"Previously supported Push 1 functionality is missing: {missing}")

    forbidden_prefixes = (
        "de/mossgrabers/controller/ni/",
        "de/mossgrabers/controller/akai/",
        "de/mossgrabers/controller/novation/",
        "de/mossgrabers/controller/faderfox/",
        "de/mossgrabers/controller/livid/",
        "de/mossgrabers/controller/nativeinstruments/",
        "com/bitwig/extension/",
    )
    foreign = [p for p in classes if p.startswith(forbidden_prefixes)]
    if foreign:
        raise SystemExit(f"Foreign controller implementation packaged: {foreign}")

    forbidden_names = (
        "Push2Display", "PushUsbDisplay", "Push2Controller", "MaschineColorManager",
        "com/studiohartman/jamepad/",
        "purejavahidapi/", "com/fasterxml/jackson/",
        "de/mossgrabers/nativefilechooser/", "com/sun/jna/",
        "DrivenByMoss-Manual.pdf",
        "de/mossgrabers/bitwig/framework/usb/",
    )
    leftovers = [p for p in entries if any(name in p for name in forbidden_names)]
    if leftovers:
        raise SystemExit(f"Forbidden controller code or Raindrops dependency packaged: {leftovers}")

    # Raindrops is an explicitly supported Push 1 Note-menu view. Verify both
    # its implementation and the controller/enum registration in the package.
    raindrops_setup = archive.read("de/mossgrabers/controller/ableton/push/PushControllerSetup.class")
    views_class = archive.read("de/mossgrabers/framework/view/Views.class")
    if b"RaindropsView" not in raindrops_setup or b"RAINDROPS" not in views_class:
        raise SystemExit("Raindrops is not registered in the packaged Push 1 controller")

    definition_class = archive.read("de/mossgrabers/controller/ableton/push/PushControllerDefinition.class")
    if b"Push 2" in definition_class or b"Ableton Push 2" in definition_class or b"2982" in definition_class:
        raise SystemExit("PushControllerDefinition still contains Push 2 discovery metadata")
    definition_literals = archive.read("de/mossgrabers/controller/ableton/push/PushControllerDefinition.class")
    for expected in (b"DB830BE9-77B3-46F5-8F97-744901A94B56", b"Ableton Push Live Port", b"MIDIIN (%sAbleton Push)"):
        if expected not in definition_literals:
            raise SystemExit(f"Push 1 Live Port discovery metadata is missing: {expected!r}")
    if b"Ableton Push User Port" in definition_literals or b"MIDIIN2 (%sAbleton Push)" in definition_literals:
        raise SystemExit("Push 1 discovery must not select the User Port")

    display_class = archive.read("de/mossgrabers/controller/ableton/push/controller/Push1Display.class")
    if b"Push1DisplayProtocol" not in display_class:
        raise SystemExit("Push1Display is not delegated to the dedicated protocol engine")
    protocol_class = archive.read("de/mossgrabers/controller/ableton/push/controller/Push1DisplayProtocol.class")
    for header in (
        b"F0 47 7F 15 18 00 45 00",
        b"F0 47 7F 15 19 00 45 00",
        b"F0 47 7F 15 1A 00 45 00",
        b"F0 47 7F 15 1B 00 45 00",
    ):
        if header not in protocol_class:
            raise SystemExit(f"Push 1 LCD SysEx row header is missing from protocol engine: {header!r}")

    setup_class = archive.read("de/mossgrabers/controller/ableton/push/PushControllerSetup.class")
    if b"isPush2" in setup_class or b"Push2Display" in setup_class:
        raise SystemExit("PushControllerSetup still contains Push 2 runtime branches")

    service_path = "META-INF/services/com.bitwig.extension.ExtensionDefinition"
    service = archive.read(service_path).decode("utf-8").strip()
    if service != "de.mossgrabers.bitwig.controller.ableton.push.Push1ControllerExtensionDefinition":
        raise SystemExit(f"Unexpected extension registrations: {service}")

    # Preserve the upstream and project license texts and attribution in the
    # installable extension, not only in the source repository.
    required_notices = ("META-INF/LICENSE", "META-INF/GPL-3.0.txt", "META-INF/NOTICE")
    missing_notices = [name for name in required_notices if name not in entries]
    if missing_notices:
        raise SystemExit(f"Required packaged license/provenance notices are missing: {missing_notices}")
    upstream_license = archive.read("META-INF/LICENSE").decode("utf-8", errors="replace")
    project_license = archive.read("META-INF/GPL-3.0.txt").decode("utf-8", errors="replace")
    provenance_notice = archive.read("META-INF/NOTICE").decode("utf-8", errors="replace")
    if "GNU LESSER GENERAL PUBLIC LICENSE" not in upstream_license:
        raise SystemExit("Packaged DrivenByMoss license is not the upstream LGPL-3.0 text")
    if "GNU GENERAL PUBLIC LICENSE" not in project_license:
        raise SystemExit("Packaged PUSHdriver GPL-3.0 license text is missing or invalid")
    if "DrivenByMoss 19.2.2" not in provenance_notice or "GNU LGPL version 3.0" not in provenance_notice:
        raise SystemExit("Packaged NOTICE does not identify the upstream source and license")

    # Verify every copied runtime resource is present byte-for-byte. This covers
    # device metadata, all SVG UI assets, and the extension help PDF.
    resource_root = Path("src/main/resources")
    missing_resources = []
    changed_resources = []
    for resource in sorted(path for path in resource_root.rglob("*") if path.is_file()):
        relative = resource.relative_to(resource_root).as_posix()
        if relative not in entries:
            missing_resources.append(relative)
        elif archive.read(relative) != resource.read_bytes():
            changed_resources.append(relative)
    if missing_resources or changed_resources:
        raise SystemExit(
            f"Runtime resource packaging mismatch; missing={missing_resources}, "
            f"changed={changed_resources}"
        )

    manifest = archive.read("META-INF/MANIFEST.MF").decode("utf-8", errors="replace")
    if "Implementation-Version: 19.2.2" not in manifest:
        raise SystemExit("The extension manifest does not identify the pinned 19.2.2 runtime")

# The upstream PDF is human-readable documentation, not a runtime classpath
# resource. Keep it byte-for-byte in the separate Bitwig distribution archive.
distribution = Path("target/PUSHdriver-19.2.2-Bitwig.zip")
manual = Path("DrivenByMoss-Manual.pdf")
if not distribution.is_file() or distribution.stat().st_size == 0:
    raise SystemExit("PUSHdriver distribution archive is missing")
if not manual.is_file():
    raise SystemExit("Separate DrivenByMoss manual is missing")
with ZipFile(distribution) as distribution_archive:
    manual_name = "DrivenByMoss-Manual.pdf"
    if manual_name not in distribution_archive.namelist():
        raise SystemExit("Distribution archive is missing DrivenByMoss-Manual.pdf")
    if distribution_archive.read(manual_name) != manual.read_bytes():
        raise SystemExit("Distribution archive manual differs from the verified source PDF")

# Resolve every class-level dependency against the JDK, the Bitwig API and the
# shaded extension itself. A successful compile alone cannot detect missing
# runtime classes hidden behind reflective or rarely used controller paths.
api_candidates = (
    Path.home() / ".m2/repository/com/bitwig/extension-api/17/extension-api-17.jar",
    Path("maven-local-repository/com/bitwig/extension-api/17/extension-api-17.jar"),
)
api = next((candidate for candidate in api_candidates if candidate.is_file()), None)
if api is None:
    raise SystemExit("Bitwig Extension API 17 JAR is unavailable for dependency analysis")
dependency_check = subprocess.run(
    ["jdeps", "--multi-release", "17", "--missing-deps", "--class-path", str(api), str(jar)],
    capture_output=True, text=True,
)
if dependency_check.returncode != 0:
    raise SystemExit(f"jdeps failed: {dependency_check.stderr}")
if dependency_check.stdout.strip():
    raise SystemExit("Unresolved runtime class dependencies detected:\n" + dependency_check.stdout)

with ZipFile(jar) as package:
    entry_metadata = package.infolist()
resource_entries = [entry for entry in entry_metadata if not entry.filename.endswith(".class")]
print(
    f"Package metrics: {jar.stat().st_size} bytes; {len(classes)} classes; "
    f"{len(entries)} entries; {sum(item.file_size for item in resource_entries)} uncompressed resource bytes."
)
print(f"Verified {jar.name}: {len(classes)} classes; Push 1 only; resources complete; no unresolved class dependencies.")
