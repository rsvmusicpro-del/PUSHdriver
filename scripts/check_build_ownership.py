#!/usr/bin/env python3
"""Enforce PUSHdriver ownership of its Maven and Bitwig packaging descriptors."""
from __future__ import annotations

import json
from pathlib import Path
import sys
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[1]
POM = ROOT / "pom.xml"
ASSEMBLY = ROOT / "build/assembly/dep.xml"
MANIFEST = ROOT / "vendor/DrivenByMoss/UPSTREAM-MANIFEST.json"
PREPARE = ROOT / "scripts/prepare_push1.py"
VENDOR_SCRIPT = ROOT / "scripts/vendor_drivenbymoss.py"
NS = {"m": "http://maven.apache.org/POM/4.0.0"}


def main() -> int:
    errors: list[str] = []
    for path in (POM, ASSEMBLY, MANIFEST, PREPARE, VENDOR_SCRIPT):
        if not path.is_file():
            errors.append(f"Required project-owned build input is missing: {path.relative_to(ROOT)}")
    if errors:
        return report(errors)

    try:
        pom = ET.parse(POM).getroot()
        manifest = json.loads(MANIFEST.read_text(encoding="utf-8"))
    except (ET.ParseError, OSError, json.JSONDecodeError) as error:
        return report([f"Cannot parse build ownership inputs: {error}"])

    project = {
        "groupId": pom.findtext("m:groupId", namespaces=NS),
        "artifactId": pom.findtext("m:artifactId", namespaces=NS),
        "name": pom.findtext("m:name", namespaces=NS),
        "version": pom.findtext("m:version", namespaces=NS),
    }
    expected = {"groupId": "io.pushdriver", "artifactId": "PUSHdriver", "name": "PUSHdriver", "version": "19.2.2"}
    for key, value in expected.items():
        if project.get(key) != value:
            errors.append(f"Project-owned Maven {key} must be {value!r}, got {project.get(key)!r}")

    dependencies = {
        (item.findtext("m:groupId", default="", namespaces=NS),
         item.findtext("m:artifactId", default="", namespaces=NS))
        for item in pom.findall(".//m:dependency", NS)
    }
    if ("com.bitwig", "extension-api") not in dependencies:
        errors.append("Maven descriptor must depend on Bitwig Extension API")
    if not any(
        item.findtext("m:groupId", namespaces=NS) == "com.bitwig"
        and item.findtext("m:artifactId", namespaces=NS) == "extension-api"
        and item.findtext("m:version", namespaces=NS) == "17"
        for item in pom.findall(".//m:dependency", NS)
    ):
        errors.append("Maven descriptor must pin Bitwig Extension API 17")
    forbidden_dependencies = {
        ("com.badlogicgames.jamepad", "jamepad"),
        ("purejavahidapi", "purejavahidapi"),
        ("net.java.dev.jna", "jna"),
        ("net.java.dev.jna", "jna-platform"),
        ("com.fasterxml.jackson.core", "jackson-databind"),
        ("de.mossgrabers", "DrivenByMoss"),
        ("de.mossgrabers", "nativefilechooser"),
    }
    for dependency in sorted(dependencies & forbidden_dependencies):
        errors.append(f"Unneeded upstream/non-Push dependency remains: {dependency[0]}:{dependency[1]}")

    plugins = {
        item.findtext("m:artifactId", default="", namespaces=NS)
        for item in pom.findall(".//m:build/m:plugins/m:plugin", NS)
    }
    if "copy-rename-maven-plugin" in plugins:
        errors.append("Maven install must not rename the project artifact to DrivenByMoss.bwextension")

    assembly_plugin = next(
        (plugin for plugin in pom.findall(".//m:plugin", NS)
         if plugin.findtext("m:artifactId", namespaces=NS) == "maven-assembly-plugin"),
        None,
    )
    descriptor_path = (
        assembly_plugin.findtext("m:configuration/m:descriptors/m:descriptor", namespaces=NS)
        if assembly_plugin is not None else None
    )
    if descriptor_path != "src/assembly/dep.xml":
        errors.append(f"Maven assembly descriptor must use generated project-owned path, got {descriptor_path!r}")

    assembly = ASSEMBLY.read_text(encoding="utf-8")
    if "<id>Bitwig</id>" not in assembly or "<include>*.bwextension</include>" not in assembly:
        errors.append("Project-owned Bitwig assembly descriptor is incomplete")

    prepare = PREPARE.read_text(encoding="utf-8")
    if 'root / "build/assembly/dep.xml"' not in prepare:
        errors.append("Assembly preparation must copy the project-owned descriptor")
    if 'upstream / "pom.xml"' in prepare or 'upstream / "src/assembly/dep.xml"' in prepare:
        errors.append("Build preparation still imports upstream Maven/assembly descriptors")
    if 'DB830BE9-77B3-46F5-8F97-744901A94B56' not in prepare:
        errors.append("PUSHdriver must keep its own stable Bitwig extension UUID")
    if 'super (EXTENSION_ID_MK_I, "Push 1", "Ableton", 1, 1);' not in prepare:
        errors.append("Bitwig hardware metadata must identify Ableton Push 1 and declare one MIDI input and output port")

    vendor_script = VENDOR_SCRIPT.read_text(encoding="utf-8")
    copy_files = vendor_script.split("COPY_FILES = (", 1)[-1].split(")", 1)[0]
    if '"pom.xml"' in copy_files or '"src/assembly/dep.xml"' in copy_files:
        errors.append("Vendor script still copies upstream build descriptors")

    vendor_paths = {entry.get("path") for entry in manifest.get("files", []) if isinstance(entry, dict)}
    for path in ("pom.xml", "src/assembly/dep.xml"):
        if path in vendor_paths or (ROOT / "vendor/DrivenByMoss" / path).exists():
            errors.append(f"Upstream build descriptor must not be in the vendor snapshot: {path}")

    return report(errors)


def report(errors: list[str]) -> int:
    if errors:
        for error in errors:
            print("BUILD OWNERSHIP ERROR: " + error, file=sys.stderr)
        return 1
    print("Build ownership passed: Maven identity, dependencies, assembly and vendor boundary are PUSHdriver-owned.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
