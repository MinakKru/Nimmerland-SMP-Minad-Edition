"""Draws the graphs of the pages from docs/load-times.csv and docs/frame-rates.csv. Needs Python 3.9 or newer and nothing
else.

python docs/graphs.py read latest.log     prints the stages of one start, for load-times.csv
python docs/graphs.py draw                draws the graphs again
python docs/graphs.py table               prints the tables for load-times.md and frame-rates.md
"""
import csv
import pathlib
import re
import sys
from xml.sax.saxutils import escape

DOCS = pathlib.Path(__file__).resolve().parent
STAGES = ["Find and link mods", "Start Minecraft", "Set up mods", "Load models and textures"]
# The first line in latest.log that belongs to the next stage. ModernFix writes the last one.
ENDS = ["Launching target '", "Backend library: ", "Reloading ResourceManager: ", "Game took "]
LIGHT = {"name": "light", "text": "#1f2328", "muted": "#59636e", "grid": "#d8dee4", "surface": "#ffffff",
         "plain": "#8c959f", "bar": "#257de0", "dot": "#0e3d7e",
         "stages": ["#257de0", "#f47230", "#00b894", "#f2a600"]}
DARK = {"name": "dark", "text": "#f0f6fc", "muted": "#9198a1", "grid": "#30363d", "surface": "#0d1117",
        "plain": "#7d8590", "bar": "#338ced", "dot": "#cce3fd",
        "stages": ["#338ced", "#e76624", "#00a888", "#d28e05"]}
WIDTH, LEFT, RIGHT = 760, 8, 74
# The columns of frame-rates.csv. The first ones are in frames per second and make the graph.
PLACES = ["First 15 seconds in a world", "Looking around", "Flying", "60 Pokémon around you"]
STOPS = "Standstills"


def read(log):
    """Seconds of each stage. ModernFix counts from the start of Java, so its number gives the moment of the start."""
    times = []
    for line in pathlib.Path(log).read_text(encoding="utf-8", errors="replace").splitlines():
        if len(times) < len(ENDS) and ENDS[len(times)] in line:
            stamp = re.match(r"\[(\d+)\w+ (\d+):(\d+):(\d+\.\d+)\]", line)
            day, hour, minute, second = stamp.groups()
            times.append(int(day) * 86400 + int(hour) * 3600 + int(minute) * 60 + float(second))
            if len(times) == len(ENDS):
                total = float(re.search(r"Game took ([\d.]+) seconds", line).group(1))
    if len(times) < len(ENDS):
        sys.exit(f"{log} has no line with: {ENDS[len(times)]}")
    times.insert(0, times[-1] - total)
    return [round(b - a, 1) for a, b in zip(times, times[1:])]


def starts():
    """The setups in the order of the file, each with the stages of its starts."""
    setups = {}
    with open(DOCS / "load-times.csv", encoding="utf-8", newline="") as file:
        for row in csv.DictReader(file):
            setups.setdefault(row["Setup"], []).append([float(row[stage]) for stage in STAGES])
    return setups


def plays():
    """The setups in the order of the file, each with its runs. A run has a number for every column."""
    setups = {}
    with open(DOCS / "frame-rates.csv", encoding="utf-8", newline="") as file:
        for row in csv.DictReader(file):
            setups.setdefault(row["Setup"], []).append({name: float(row[name]) for name in PLACES + [STOPS]})
    return setups


def average(numbers):
    return sum(numbers) / len(numbers)


def stage_averages(runs):
    return [average([run[i] for run in runs]) for i in range(len(STAGES))]


def text(x, y, words, colour, size=15, weight=400, anchor="start"):
    return (f'<text x="{x:.1f}" y="{y:.1f}" fill="{colour}" font-size="{size}" font-weight="{weight}" '
            f'text-anchor="{anchor}">{escape(words)}</text>')


def width_of(words, size):
    """About as wide as the words are in the usual fonts."""
    return size * sum(0.29 if c in "fijlrtI .,'" else 0.86 if c in "mwMW" else 0.57 for c in words)


def number(x, y, words, theme):
    """A total behind a bar, on a piece of background so that no line of the grid runs through it."""
    return [f'<rect x="{x - 3:.1f}" y="{y - 16:.1f}" width="{width_of(words, 17) + 8:.0f}" height="21" '
            f'fill="{theme["surface"]}"/>', text(x, y, words, theme["text"], 17, 600)]


def bar(x, y, width, height, colour, round_end):
    """Square on the left, and rounded on the right if it is the end."""
    r = 4 if round_end else 0
    return (f'<path fill="{colour}" d="M{x:.1f} {y}h{width - r:.1f}q{r} 0 {r} {r}v{height - 2 * r}'
            f'q0 {r} -{r} {r}h-{width - r:.1f}z"/>')


def graph(theme, title, subtitle, rows, draw_row, longest, words, legend=(), step=20, unit=" s", space=66):
    """The rows are drawn one below the other by draw_row. The words are for those who cannot see the graph."""
    end = int(longest // step + 1) * step
    scale = (WIDTH - LEFT - RIGHT) / end
    top = 100 if legend else 66
    height = top + len(rows) * space + 30
    out = [text(LEFT, 24, title, theme["text"], 19, 600), text(LEFT, 47, subtitle, theme["muted"])]
    x = LEFT
    for name, colour in legend:
        out.append(f'<rect x="{x:.1f}" y="66" width="12" height="12" rx="3" fill="{colour}"/>')
        out.append(text(x + 18, 77, name, theme["text"], 14))
        x += 18 + width_of(name, 14) + 24
    for tick in range(0, end + 1, step):
        x = LEFT + tick * scale
        out.append(f'<path d="M{x:.1f} {top + 4}V{height - 26}" stroke="{theme["grid"]}"/>')
        anchor = "start" if tick == 0 else "middle"
        out.append(text(x, height - 8, f"{tick}{unit}" if tick else "0", theme["muted"], 13, 400, anchor))
    for i, (name, runs) in enumerate(rows.items()):
        y = top + i * space
        out.append(f'<rect x="{LEFT}" y="{y + 6}" width="{width_of(name, 15) + 12:.0f}" height="20" '
                   f'fill="{theme["surface"]}"/>')
        out.append(text(LEFT, y + 21, name, theme["text"], 15, 600))
        out += draw_row(theme, i, runs, y + 30, scale)
    label = escape(f"{title}. {words}", {'"': "&quot;"})
    return (f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {WIDTH} {height}" width="{WIDTH}" '
            f'height="{height}" role="img" aria-label="{label}" '
            'font-family="-apple-system, BlinkMacSystemFont, \'Segoe UI\', \'Noto Sans\', Helvetica, Arial, '
            'sans-serif">\n' + "\n".join(out) + "\n</svg>\n")


def total_row(theme, index, runs, y, scale):
    totals = [sum(run) for run in runs]
    out = [bar(LEFT, y, average(totals) * scale, 24, theme["plain" if index == 0 else "bar"], True)]
    for total in totals:
        out.append(f'<circle cx="{LEFT + total * scale:.1f}" cy="{y + 12}" r="4.5" '
                   f'fill="{theme["text"] if index == 0 else theme["dot"]}" stroke="{theme["surface"]}" '
                   'stroke-width="2"/>')
    x = LEFT + max(totals + [average(totals)]) * scale + 12
    return out + number(x, y + 18, f"{average(totals):.0f} s", theme)


def stage_row(theme, index, runs, y, scale):
    out, x = [], LEFT
    for i, seconds in enumerate(stage_averages(runs)):
        width, last = seconds * scale, i == len(STAGES) - 1
        out.append(bar(x, y, width - (0 if last else 2), 28, theme["stages"][i], last))
        out.append(text(x + 8, y + 19, f"{seconds:.1f} s", "#ffffff" if i == 0 else "#0b0b0b", 14, 600))
        x += width
    return out + number(x + 10, y + 20, f"{average([sum(run) for run in runs]):.1f} s", theme)


def play_row(theme, index, setups, y, scale):
    """One thin bar for each setup."""
    out = []
    for i, (runs, colour) in enumerate(zip(setups.values(), play_colours(theme))):
        top = y + i * 20
        out.append(bar(LEFT, top, average(runs) * scale, 17, colour, True))
        for fps in runs:
            out.append(f'<circle cx="{LEFT + fps * scale:.1f}" cy="{top + 8.5}" r="4" fill="{theme["text"]}" '
                       f'stroke="{theme["surface"]}" stroke-width="2"/>')
        out += number(LEFT + max(runs + [average(runs)]) * scale + 12, top + 14, f"{average(runs):.0f}", theme)
    return out


def play_colours(theme):
    return [theme["plain"], theme["bar"], theme["dot"]]


def many(setups, what):
    count = {len(runs) for runs in setups.values()}
    return f"{count.pop()} {what}" if len(count) == 1 else f"several {what}"


def draw():
    rows, setups = starts(), plays()
    places = {place: {name: [run[place] for run in runs] for name, runs in setups.items()} for place in PLACES}
    longest = max(sum(run) for runs in rows.values() for run in runs)
    fastest = max(max(runs) for place in places.values() for runs in place.values())
    times = " ".join(f"{name}: {average([sum(run) for run in runs]):.0f} s." for name, runs in rows.items())
    frames = " ".join(f"{place}: " + ", ".join(f"{average(runs):.0f} with {name}" for name, runs in by_setup.items())
                      + "." for place, by_setup in places.items())
    for theme in (LIGHT, DARK):
        for name, svg in {
            "load-time": graph(theme, "Time until the title screen", f"Average of {many(rows, 'starts')}. Each dot is "
                               "one start. Shorter is better.", rows, total_row, longest, times),
            "stages": graph(theme, "Where the time goes", f"Average of {many(rows, 'starts')}, split into the stages "
                            "of the start.", rows, stage_row, longest, times, list(zip(STAGES, theme["stages"]))),
            "frame-rates": graph(theme, "Frames per second", f"Average of {many(setups, 'runs')}. Each dot is one "
                                 "run. Longer is better.", places, play_row, fastest, frames,
                                 list(zip(setups, play_colours(theme))), 10, "", 104),
        }.items():
            (DOCS / "images" / f"{name}-{theme['name']}.svg").write_text(svg, encoding="utf-8", newline="\n")


def play_table():
    setups = plays()

    def row(name, column, digits, unit=""):
        cells = [f"**{average([run[column] for run in runs]):.{digits}f}{unit}** ("
                 + " / ".join(f"{run[column]:.{digits}f}" for run in runs) + ")" for runs in setups.values()]
        print(f"| {name} | " + " | ".join(cells) + " |")

    print("| | " + " | ".join(setups) + " |\n|---|" + "---:|" * len(setups))
    for place in PLACES:
        row(place, place, 0)
    row("Standstills in the whole tour", STOPS, 1, " s")


def table():
    rows = starts()
    print("| Setup | " + " | ".join(STAGES) + " | **Total** |\n|---|" + "---:|" * (len(STAGES) + 1))
    for name, runs in rows.items():
        cells = [f"{seconds:.1f} s" for seconds in stage_averages(runs)]
        print(f"| {name} | " + " | ".join(cells) + f" | **{average([sum(run) for run in runs]):.1f} s** |")
    print("\n| Setup | " + " | ".join(f"Start {i + 1}" for i in range(max(map(len, rows.values())))) + " |\n|---|"
          + "---:|" * max(map(len, rows.values())))
    for name, runs in rows.items():
        print(f"| {name} | " + " | ".join(f"{sum(run):.1f} s" for run in runs) + " |")


if __name__ == "__main__":
    sys.stdout.reconfigure(encoding="utf-8")
    if sys.argv[1:2] == ["read"] and len(sys.argv) == 3:
        stages = read(sys.argv[2])
        print(",".join(map(str, stages)), f"  total {sum(stages):.1f} s")
    elif sys.argv[1:] == ["draw"]:
        draw()
    elif sys.argv[1:] == ["table"]:
        table()
        print()
        play_table()
    else:
        sys.exit(__doc__)
