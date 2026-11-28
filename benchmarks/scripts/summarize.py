#!/usr/bin/env python3
"""Summarize JMH JSON results into markdown comparison tables.

usage: summarize.py results.json [more.json ...] [--out report.md] [--only AccessBench]

Benchmark methods are named  <scenario>_<implementation>  (e.g. seqRead_jarray). For every scenario
and size the report shows each implementation's time, its ratio to a baseline (the plain Java primitive
or object array when one exists, else ArrayList), marks the fastest, and lists allocation per op.
Ratios >1 mean SLOWER than the baseline. Nothing is filtered: every implementation is listed.
"""
import argparse, json, sys
from collections import defaultdict

NOISY_PCT = 25   # cells whose 99.9% CI exceeds this are flagged as unreliable
BASELINES = ["intArray", "doubleArray", "stringArray", "objectArray", "flatIntArray", "intArrayCopyOf"]


def fmt_time(ns):
    for unit, div in (("s", 1e9), ("ms", 1e6), ("µs", 1e3)):
        if ns >= div:
            return f"{ns / div:.3g} {unit}"
    return f"{ns:.3g} ns"


def fmt_bytes(b):
    for unit, div in (("MiB", 1 << 20), ("KiB", 1 << 10)):
        if b >= div:
            return f"{b / div:.3g} {unit}"
    return f"{b:.0f} B"


def load(paths):
    rows = []
    for p in paths:
        with open(p) as f:
            for r in json.load(f):
                cls, _, method = r["benchmark"].rpartition(".")
                scenario, _, impl = method.partition("_")
                if not impl:
                    scenario, impl = method, "?"
                alloc = None
                for k, v in r.get("secondaryMetrics", {}).items():
                    if "gc.alloc.rate.norm" in k:
                        alloc = v["score"]
                rows.append(dict(cls=cls.split(".")[-1], scenario=scenario, impl=impl,
                                 n=int(r["params"].get("n", 0)), score=r["primaryMetric"]["score"],
                                 err=r["primaryMetric"]["scoreError"], unit=r["primaryMetric"]["scoreUnit"],
                                 alloc=alloc))
    return rows


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("files", nargs="+")
    ap.add_argument("--out")
    ap.add_argument("--only")
    a = ap.parse_args()
    rows = load(a.files)
    if a.only:
        rows = [r for r in rows if a.only in r["cls"]]
    if any(r["unit"] != "ns/op" for r in rows):
        sys.exit("only ns/op results are supported")

    tree = defaultdict(lambda: defaultdict(lambda: defaultdict(dict)))   # cls -> scenario -> n -> impl -> row
    for r in rows:
        tree[r["cls"]][r["scenario"]][r["n"]][r["impl"]] = r

    noisy = sum(1 for r in rows if r["err"] / r["score"] * 100 > NOISY_PCT)
    out = ["# JMH results summary", ""]
    if noisy:
        out += [f"> ⚠ **{noisy} of {len(rows)} results have a confidence interval wider than ±{NOISY_PCT}%** "
                "(marked ⚠). Do not draw conclusions from those cells; re-run with more forks/iterations on a quiet machine.", ""]
    out += [
           "Time is mean time per invocation (one invocation performs the scenario's full loop, see the benchmark "
           "source). Ratio = time / baseline time (>1 = slower). **Bold** = fastest. ± is JMH's 99.9% CI.", ""]
    for cls in sorted(tree):
        out += [f"## {cls}", ""]
        for scenario in sorted(tree[cls]):
            by_n = tree[cls][scenario]
            impls = sorted({i for n in by_n for i in by_n[n]})
            base = next((b for b in BASELINES if b in impls), "arrayList" if "arrayList" in impls else impls[0])
            out += [f"### {scenario}  (baseline: `{base}`)", "",
                    "| n | " + " | ".join(impls) + " |", "|---:|" + "---:|" * len(impls)]
            for n in sorted(by_n):
                cells, best = [], min(r["score"] for r in by_n[n].values())
                b = by_n[n].get(base, {}).get("score")
                for i in impls:
                    r = by_n[n].get(i)
                    if r is None:
                        cells.append("–"); continue
                    rel = r['err'] / r['score'] * 100
                    txt = f"{fmt_time(r['score'])} ±{rel:.0f}%" + (" ⚠" if rel > NOISY_PCT else "")
                    if b and i != base:
                        txt += f" ({r['score'] / b:.2f}×)"
                    cells.append(f"**{txt}**" if r["score"] == best else txt)
                out.append(f"| {n:,} | " + " | ".join(cells) + " |")
            if any(r["alloc"] for n in by_n for r in by_n[n].values()):
                out += ["", "Allocation per invocation (`-prof gc`):", "",
                        "| n | " + " | ".join(impls) + " |", "|---:|" + "---:|" * len(impls)]
                for n in sorted(by_n):
                    out.append(f"| {n:,} | " + " | ".join(
                        fmt_bytes(by_n[n][i]["alloc"]) if i in by_n[n] and by_n[n][i]["alloc"] is not None else "–"
                        for i in impls) + " |")
            out.append("")
    text = "\n".join(out)
    if a.out:
        open(a.out, "w").write(text)
        print(f"wrote {a.out} ({len(rows)} results)")
    else:
        print(text)


if __name__ == "__main__":
    main()
