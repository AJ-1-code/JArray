#!/usr/bin/env python3
"""Before/after comparison of two JMH result sets, with a machine-drift control.

usage: compare.py --before a.json [b.json ...] --after c.json [d.json ...] [--all] [--out report.md]

* Matches results by (class, scenario, implementation, n). Renamed benchmarks are mapped via ALIASES.
* Benchmarks that do not involve JArray (int[], ArrayList, fastutil, ...) never change between two runs of the
  same suite, so their before/after ratio measures MACHINE DRIFT (thermals, power plan, background load). Each JArray
  ratio is divided by the drift of the control benchmarks in the SAME scenario and size (e.g. the int[] and ArrayList
  rows next to it). This matters: CPU-bound loops and memory-bound copies drift by different amounts, so one global
  figure would mis-correct both. Only a scenario with no control of its own falls back to the global figure (marked *).
* A change is only labelled faster/slower when it exceeds max(10%, 2x the combined measurement noise);
  everything else is marked "same". By default only JArray rows are listed (--all lists everything).
"""
import argparse, json, math

CONTROL = {"intArray", "flatIntArray", "intArrayCopyOf", "intArrayClone", "intArrayArraycopy", "intArray2d",
           "objectArray", "doubleArray", "stringArray", "arrayList", "arrayListOfObject", "stringArrayList",
           "fastutil", "eclipse", "intArrayAddLoop", "flatIntArrayClone", "intArray2dClone"}

# method names that were renamed between suite versions: old -> (scenario, impl)
ALIASES = {
    "buildObjectArray": ("build", "objectArray"), "buildObjectList": ("build", "arrayListOfObject"),
    "buildJArray": ("build", "jarray"),
    "full_stringArray": ("fullString", "stringArray"), "full_stringArrayList": ("fullString", "arrayList"),
    "full_stringJarray": ("fullString", "jarray"),
}


def load(paths):
    out = {}
    for p in paths:
        for r in json.load(open(p)):
            cls, _, method = r["benchmark"].rpartition(".")
            scenario, impl = ALIASES.get(method) or tuple((method.partition("_")[0], method.partition("_")[2]))
            alloc = next((v["score"] for k, v in r.get("secondaryMetrics", {}).items() if "gc.alloc.rate.norm" in k), None)
            out[(cls.split(".")[-1].replace("Bench", ""), scenario, impl, int(r["params"].get("n", 0)))] = (
                r["primaryMetric"]["score"], r["primaryMetric"]["scoreError"], alloc)
    return out


def fmt_t(ns):
    return f"{ns:.0f} ns" if ns < 1e3 else f"{ns / 1e3:.1f} µs" if ns < 1e6 else f"{ns / 1e6:.2f} ms"


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--before", nargs="+", required=True)
    ap.add_argument("--after", nargs="+", required=True)
    ap.add_argument("--all", action="store_true")
    ap.add_argument("--out")
    a = ap.parse_args()
    B, N = load(a.before), load(a.after)
    common = [k for k in B if k in N]
    ctl = [N[k][0] / B[k][0] for k in common if k[2] in CONTROL]
    drift = math.exp(sum(map(math.log, ctl)) / len(ctl)) if ctl else 1.0
    L = [f"# Before / after comparison", "",
         f"Machine-drift control: {len(ctl)} JArray-independent benchmarks changed by a geometric mean of "
         f"**{(drift - 1) * 100:+.1f}%** between the runs"
         + (f" (range {min(ctl):.2f}x to {max(ctl):.2f}x)." if ctl else ". No control benchmarks in common: ratios are NOT drift-corrected."),
         "JArray ratios below are divided by that figure. `speedup > 1` = faster after the change.", "",
         "| benchmark | n | before | after | speedup | verdict | allocation before → after |", "|---|---:|---:|---:|---:|---|---|"]
    faster = slower = same = 0
    for k in sorted(common):
        if not a.all and k[2] not in ("jarray",) and not k[2].startswith("jarray"):
            continue
        b, n = B[k], N[k]
        own = [N[c][0] / B[c][0] for c in common if c[:2] == k[:2] and c[3] == k[3] and c[2] in CONTROL]
        local = math.exp(sum(map(math.log, own)) / len(own)) if own else None
        adj = (n[0] / b[0]) / (1.0 if k[2] in CONTROL else (local if local else drift))
        noise = math.hypot(b[1] / b[0], n[1] / n[0])
        sp = 1 / adj
        disagree = len(own) >= 2 and max(own) / min(own) > 1.25
        if k[2] in CONTROL:
            verdict = "control (machine drift, not counted)"
        elif disagree:
            verdict = "inconclusive (its controls disagree by >25%)"
            same += 0
        elif abs(math.log(adj)) > max(math.log(1.10), 2 * noise):
            verdict = "**faster**" if sp > 1 else "**slower**"
            faster += sp > 1; slower += sp < 1
        else:
            verdict = "same"; same += 1
        al = f"{b[2]:,.0f} → {n[2]:,.0f} B" if b[2] is not None and n[2] is not None and max(b[2], n[2]) > 100 else ""
        mark = "" if (k[2] in CONTROL or local) else " *"
        L.append(f"| {k[0]}.{k[1]}_{k[2]}{mark} | {k[3]:,} | {fmt_t(b[0])} | {fmt_t(n[0])} | {sp:.2f}x | {verdict} | {al} |")
    inconclusive = sum(1 for l in L if "inconclusive" in l)
    L += ["", f"**Summary:** {faster} faster, {slower} slower, {same} unchanged (within noise), {inconclusive} inconclusive."]
    text = "\n".join(L)
    if a.out:
        open(a.out, "w").write(text); print("wrote", a.out)
    print(text if not a.out else f"{faster} faster, {slower} slower, {same} same")


if __name__ == "__main__":
    main()
