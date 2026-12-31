"""Verify the offline tests reject three isolated changes to temporary sources."""
import os
import subprocess
import sys
import tempfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SRC = ROOT / "src/ph/tapat/pos"
CASES = [
    ("Pricing", "round suggested price down",
     "multiply(valueOf(step)), 0, RoundingMode.CEILING",
     "multiply(valueOf(step)), 0, RoundingMode.FLOOR",
     "including ₱24 delivery"),
    ("Pricing", "include expired lots",
     "left == 0 || Book.expired(lot)", "left == 0",
     "expired only"),
    ("Catalog", "accept unrelated product codes",
     'if(requested.equals(returned))return true;', 'if(returned!=null)return true;',
     "Mismatched code"),
]


def run(jar, target, mutation=None):
    with tempfile.TemporaryDirectory() as folder:
        source = SRC / (target + ".java")
        if mutation:
            old, new = mutation
            original = source.read_text(encoding="utf-8")
            if original.count(old) != 1:
                raise RuntimeError(f"Expected one match for {old!r} in {source}")
            source = Path(folder) / source.name
            source.write_text(original.replace(old, new), encoding="utf-8")
        sources = [source, ROOT / "tests" / (target + "Check.java")]
        if target == "Pricing":
            sources.append(SRC / "Book.java")
        subprocess.run(["java", "-m", "jdk.compiler/com.sun.tools.javac.Main",
                        "-encoding", "UTF-8", "-cp", jar, "-d", folder, *sources], check=True)
        return subprocess.run(["java", "-Dfile.encoding=UTF-8", "-cp", folder + os.pathsep + jar,
                               "ph.tapat.pos." + target + "Check"],
                              capture_output=True, encoding="utf-8", timeout=30)


def main(jar):
    for target in ("Pricing", "Catalog"):
        baseline = run(jar, target)
        if baseline.returncode:
            raise RuntimeError(f"Unmodified {target} failed\n{baseline.stdout}{baseline.stderr}")
        print(baseline.stdout.strip(), flush=True)
    for target, label, old, new, expected in CASES:
        result = run(jar, target, (old, new))
        signal = 'Exception in thread "main" java.lang.AssertionError: ' + expected
        if not result.returncode or signal not in result.stderr.splitlines():
            raise RuntimeError(f"{target} / {label} did not trigger {expected!r}\n"
                               f"{result.stdout}{result.stderr}")
        print(f"Detected {target} / {label} → {expected}", flush=True)
    print(f"All {len(CASES)} seeded defects detected")


if __name__ == "__main__":
    if len(sys.argv) != 2:
        sys.exit("Usage: python3 tests/new_mutations.py /path/to/android-json.jar")
    main(str(Path(sys.argv[1]).resolve(strict=True)))
