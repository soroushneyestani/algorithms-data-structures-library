"""Check portable source text format."""

from pathlib import Path
import sys

ROOT = Path(__file__).resolve().parents[1]


def main():
    failures = []
    files = [ROOT / "pom.xml"]
    for directory in ("src", "examples", "benchmarks"):
        files.extend((ROOT / directory).rglob("*.java"))
    for path in sorted(files):
        raw = path.read_bytes()
        source = raw.decode("utf-8")
        name = path.relative_to(ROOT).as_posix()
        if b"\r" in raw or raw.startswith(b"\xef\xbb\xbf") or not raw.endswith(b"\n"):
            failures.append(f"{name}: expected UTF-8 without BOM and LF line endings")
        for number, line in enumerate(source.splitlines(), 1):
            if line.rstrip() != line or "\t" in line:
                failures.append(f"{name}:{number}: trailing whitespace or tab")
    if failures:
        print("\n".join(failures), file=sys.stderr)
    else:
        print(f"Checked text format for {len(files)} Java and Maven sources.")
    return bool(failures)


if __name__ == "__main__":
    sys.exit(main())
