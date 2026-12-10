#!/usr/bin/env python3
"""Audit advertised Push 1 features against docs, source, tests and the built extension.

This deterministic contract checker complements the independent PUSHdriver Auditor
agent. It verifies traceable evidence and package presence; it is not a semantic
proof of live Bitwig or physical hardware behavior.
"""
from __future__ import annotations

import argparse
import json
from pathlib import Path
import sys
from zipfile import BadZipFile, ZipFile

ROOT = Path(__file__).resolve().parents[1]
CONTRACT = ROOT / "docs/PUSH1-FEATURE-CONTRACT.json"


def read_text(path: Path) -> str:
    if not path.is_file():
        raise FileNotFoundError(f"required repository file is missing: {path.relative_to(ROOT)}")
    return path.read_text(encoding="utf-8")


def require_text(haystack: str, needle: str, label: str, failures: list[str]) -> None:
    if needle not in haystack:
        failures.append(f"{label}: missing required text {needle!r}")


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--extension", type=Path, default=Path("target/PUSHdriver-19.2.2.jar"))
    parser.add_argument("--report", type=Path, help="optional JSON report path")
    args = parser.parse_args()

    failures: list[str] = []
    results: list[dict[str, object]] = []
    try:
        contract = json.loads(read_text(CONTRACT))
        docs = contract["documents"]
        manual = read_text(ROOT / docs["manual"])
        traceability = read_text(ROOT / docs["traceability"])
        coverage = read_text(ROOT / docs["coverage"])
        features = contract["features"]
    except (OSError, KeyError, TypeError, json.JSONDecodeError) as error:
        print(f"FEATURE AUDIT: invalid contract or missing source document: {error}", file=sys.stderr)
        return 2

    seen_ids: set[str] = set()
    for feature in features:
        feature_id = feature.get("id", "<missing-id>")
        feature_failures: list[str] = []
        if feature_id in seen_ids:
            feature_failures.append("duplicate feature id")
        seen_ids.add(feature_id)

        section = feature.get("manual_section", "")
        require_text(manual, section, feature_id + " manual", feature_failures)
        if section:
            start = manual.find(section)
            next_heading = manual.find("\n## ", start + len(section))
            section_text = manual[start: next_heading if next_heading >= 0 else len(manual)]
        else:
            section_text = ""
        for term in feature.get("manual_terms", []):
            require_text(section_text, term, feature_id + " manual section", feature_failures)

        trace_anchor = feature.get("traceability_anchor", "")
        trace_row = next((line for line in traceability.splitlines() if trace_anchor and trace_anchor in line), "")
        if not trace_row:
            feature_failures.append(f"missing traceability row {trace_anchor!r}")
        elif not any(status in trace_row for status in feature.get("traceability_status_any", [])):
            feature_failures.append(f"traceability row has no accepted status {feature.get('traceability_status_any', [])!r}")

        for anchor in feature.get("coverage_anchors", []):
            if not any(anchor in line for line in coverage.splitlines()):
                feature_failures.append(f"missing virtual-coverage row {anchor!r}")

        for test in feature.get("tests", []):
            try:
                content = read_text(ROOT / test["path"])
            except (OSError, KeyError) as error:
                feature_failures.append(f"missing test source {test.get('path')}: {error}")
                continue
            for anchor in test.get("anchors", []):
                require_text(content, anchor, feature_id + " test " + test["path"], feature_failures)

        package_classes = set(feature.get("package_classes", []))
        for source in feature.get("sources", []):
            if not (ROOT / source).is_file():
                feature_failures.append(f"implementation source missing: {source}")
            expected_class = source.replace("src/main/java/", "").replace("overrides/java/", "").removesuffix(".java") + ".class"
            if expected_class not in package_classes:
                feature_failures.append(
                    f"source is not mapped to a required package class: {source} -> {expected_class}"
                )

        if not feature.get("tests") or not feature.get("sources") or not feature.get("package_classes"):
            feature_failures.append("feature contract must declare tests, implementation sources and package classes")

        results.append({
            "id": feature_id,
            "status": "pass" if not feature_failures else "fail",
            "checks": {
                "manual": bool(section and section in manual),
                "traceability": bool(trace_row),
                "coverage_rows": len(feature.get("coverage_anchors", [])),
                "test_files": len(feature.get("tests", [])),
                "implementation_sources": len(feature.get("sources", [])),
                "package_classes": len(feature.get("package_classes", [])),
            },
            "failures": feature_failures,
        })
        failures.extend(f"{feature_id}: {item}" for item in feature_failures)

    extension = args.extension if args.extension.is_absolute() else ROOT / args.extension
    if not extension.is_file() or extension.stat().st_size == 0:
        failures.append(f"built extension is missing or empty: {extension}")
    else:
        try:
            with ZipFile(extension) as package:
                entries = set(package.namelist())
                for feature in features:
                    feature_id = feature.get("id", "<missing-id>")
                    missing = [entry for entry in feature.get("package_classes", []) if entry not in entries]
                    if missing:
                        message = f"classes absent from built extension: {missing}"
                        failures.append(f"{feature_id}: {message}")
                        for result in results:
                            if result["id"] == feature_id:
                                result["status"] = "fail"
                                result["failures"].append(message)
                    else:
                        for result in results:
                            if result["id"] == feature_id:
                                result["checks"]["packaged_classes_present"] = len(feature.get("package_classes", []))
        except (BadZipFile, OSError) as error:
            failures.append(f"built extension is not a readable ZIP/JAR archive: {error}")

    report = {
        "schema_version": 1,
        "extension": str(extension),
        "feature_count": len(features),
        "passed_features": sum(item["status"] == "pass" for item in results),
        "failed_features": sum(item["status"] == "fail" for item in results),
        "results": results,
        "failures": failures,
    }
    if args.report:
        report_path = args.report if args.report.is_absolute() else ROOT / args.report
        report_path.parent.mkdir(parents=True, exist_ok=True)
        report_path.write_text(json.dumps(report, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")

    print(f"Push 1 feature contract: {report['passed_features']}/{report['feature_count']} features passed; {report['failed_features']} failed.")
    for item in results:
        print(f"[{item['status'].upper()}] {item['id']}")
        for failure in item["failures"]:
            print(f"  - {failure}")
    if failures:
        print("FEATURE AUDIT FAILED", file=sys.stderr)
        return 1
    print("FEATURE AUDIT PASSED: manual, traceability, virtual tests, source files and packaged classes agree.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
