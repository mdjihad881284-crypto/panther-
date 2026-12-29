package com.example.data

object StarterWorkspace {
    val files: Map<String, String> = linkedMapOf(
        "index.html" to """<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>Pulse Studio</title>
  <link rel="stylesheet" href="styles/main.css" />
</head>
<body>
  <main class="shell">
    <header class="hero">
      <span class="badge">LIVE PREVIEW</span>
      <h1>Pulse Studio</h1>
      <p>Edit HTML, CSS, or JS in CodeCraft and tap <strong>Run</strong> to see changes instantly.</p>
    </header>

    <section class="card">
      <div class="stat-row">
        <div>
          <label>Session Timer</label>
          <div id="timer" class="metric">25:00</div>
        </div>
        <div class="btn-group">
          <button id="toggleBtn" class="btn primary">Start</button>
          <button id="resetBtn" class="btn ghost">Reset</button>
        </div>
      </div>
      <div class="progress-track">
        <div id="progressBar" class="progress-fill"></div>
      </div>
    </section>

    <section class="card">
      <div class="card-head">
        <h2>Quick Tasks</h2>
        <span id="taskCount" class="pill">2 left</span>
      </div>
      <form id="taskForm" class="input-row">
        <input id="taskInput" type="text" placeholder="Add a coding task..." autocomplete="off" />
        <button type="submit" class="btn accent">Add</button>
      </form>
      <ul id="taskList" class="task-list"></ul>
    </section>
  </main>
  <script src="scripts/app.js"></script>
</body>
</html>
""",
        "styles/main.css" to """:root {
  --bg: #0f1423;
  --surface: #182038;
  --surface-alt: #1f2a48;
  --border: rgba(122, 162, 247, 0.2);
  --text: #e2e8f8;
  --muted: #8a98bd;
  --accent: #7aa2f7;
  --cyan: #7dcfff;
  --green: #9ece6a;
  --radius: 16px;
}

* {
  box-sizing: border-box;
  margin: 0;
  padding: 0;
}

body {
  font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
  background: radial-gradient(circle at top right, #1e2749 0%, var(--bg) 55%);
  color: var(--text);
  min-height: 100vh;
  padding: 20px 16px 36px;
}

.shell {
  max-width: 560px;
  margin: 0 auto;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.hero {
  padding: 12px 4px 4px;
}

.badge {
  display: inline-block;
  font-size: 11px;
  font-weight: 700;
  letter-spacing: 0.12em;
  color: var(--cyan);
  background: rgba(125, 207, 255, 0.12);
  border: 1px solid rgba(125, 207, 255, 0.28);
  padding: 4px 10px;
  border-radius: 999px;
  margin-bottom: 10px;
}

h1 {
  font-size: 28px;
  font-weight: 800;
  letter-spacing: -0.02em;
  margin-bottom: 6px;
}

.hero p {
  font-size: 14px;
  color: var(--muted);
  line-height: 1.5;
}

.card {
  background: var(--surface);
  border: 1px solid var(--border);
  border-radius: var(--radius);
  padding: 18px;
  box-shadow: 0 10px 28px rgba(0, 0, 0, 0.28);
}

.stat-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 14px;
}

label {
  display: block;
  font-size: 12px;
  color: var(--muted);
  margin-bottom: 2px;
}

.metric {
  font-size: 36px;
  font-weight: 700;
  font-variant-numeric: tabular-nums;
  color: var(--cyan);
}

.btn-group {
  display: flex;
  gap: 8px;
}

.btn {
  border: none;
  border-radius: 10px;
  padding: 10px 16px;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
  transition: transform 0.12s ease, opacity 0.15s ease;
}

.btn:active {
  transform: scale(0.96);
}

.btn.primary {
  background: var(--accent);
  color: #0b1020;
}

.btn.accent {
  background: var(--green);
  color: #0b1408;
}

.btn.ghost {
  background: var(--surface-alt);
  color: var(--text);
}

.progress-track {
  height: 8px;
  border-radius: 999px;
  background: var(--surface-alt);
  overflow: hidden;
}

.progress-fill {
  height: 100%;
  width: 0%;
  background: linear-gradient(90deg, var(--accent), var(--cyan));
  transition: width 0.25s linear;
}

.card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
}

h2 {
  font-size: 16px;
  font-weight: 700;
}

.pill {
  font-size: 12px;
  color: var(--green);
  background: rgba(158, 206, 106, 0.14);
  padding: 3px 10px;
  border-radius: 999px;
}

.input-row {
  display: flex;
  gap: 8px;
  margin-bottom: 12px;
}

input[type="text"] {
  flex: 1;
  background: var(--bg);
  color: var(--text);
  border: 1px solid var(--border);
  border-radius: 10px;
  padding: 10px 12px;
  font-size: 14px;
  outline: none;
}

input[type="text"]:focus {
  border-color: var(--accent);
}

.task-list {
  list-style: none;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.task-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  background: var(--surface-alt);
  border-radius: 10px;
  padding: 10px 12px;
  cursor: pointer;
}

.task-item.done span {
  text-decoration: line-through;
  color: var(--muted);
}

.task-dot {
  width: 10px;
  height: 10px;
  border-radius: 50%;
  background: var(--accent);
  flex-shrink: 0;
}

.task-item.done .task-dot {
  background: var(--green);
}

.task-label {
  flex: 1;
  font-size: 14px;
}
""",
        "scripts/app.js" to """const TOTAL_SECONDS = 25 * 60;
let remaining = TOTAL_SECONDS;
let timerId = null;

const tasks = [
  { id: 1, title: "Customize hero colors in styles/main.css", done: false },
  { id: 2, title: "Inspect console logs in the bottom panel", done: false }
];

const timerEl = document.getElementById("timer");
const toggleBtn = document.getElementById("toggleBtn");
const resetBtn = document.getElementById("resetBtn");
const progressBar = document.getElementById("progressBar");
const taskForm = document.getElementById("taskForm");
const taskInput = document.getElementById("taskInput");
const taskList = document.getElementById("taskList");
const taskCount = document.getElementById("taskCount");

function formatTime(sec) {
  const m = String(Math.floor(sec / 60)).padStart(2, "0");
  const s = String(sec % 60).padStart(2, "0");
  return `${'$'}{m}:${'$'}{s}`;
}

function renderTimer() {
  timerEl.textContent = formatTime(remaining);
  const pct = ((TOTAL_SECONDS - remaining) / TOTAL_SECONDS) * 100;
  progressBar.style.width = `${'$'}{pct.toFixed(1)}%`;
}

function renderTasks() {
  taskList.innerHTML = "";
  tasks.forEach((task) => {
    const li = document.createElement("li");
    li.className = "task-item" + (task.done ? " done" : "");
    li.innerHTML = `<i class="task-dot"></i><span class="task-label"></span>`;
    li.querySelector(".task-label").textContent = task.title;
    li.addEventListener("click", () => {
      task.done = !task.done;
      console.log(`Task "${'$'}{task.title}" -> ${'$'}{task.done ? "done" : "pending"}`);
      renderTasks();
    });
    taskList.appendChild(li);
  });
  const left = tasks.filter((t) => !t.done).length;
  taskCount.textContent = `${'$'}{left} left`;
}

toggleBtn.addEventListener("click", () => {
  if (timerId) {
    clearInterval(timerId);
    timerId = null;
    toggleBtn.textContent = "Start";
    console.info("Timer paused at", formatTime(remaining));
  } else {
    toggleBtn.textContent = "Pause";
    console.log("Timer started");
    timerId = setInterval(() => {
      if (remaining > 0) {
        remaining--;
        renderTimer();
      } else {
        clearInterval(timerId);
        timerId = null;
        toggleBtn.textContent = "Start";
        console.info("Session complete!");
      }
    }, 1000);
  }
});

resetBtn.addEventListener("click", () => {
  clearInterval(timerId);
  timerId = null;
  remaining = TOTAL_SECONDS;
  toggleBtn.textContent = "Start";
  renderTimer();
  console.log("Timer reset to 25:00");
});

taskForm.addEventListener("submit", (e) => {
  e.preventDefault();
  const title = taskInput.value.trim();
  if (!title) return;
  tasks.unshift({ id: Date.now(), title, done: false });
  taskInput.value = "";
  console.log("Added task:", title);
  renderTasks();
});

renderTimer();
renderTasks();
console.info("Pulse Studio initialized with", tasks.length, "tasks.");
""",
        "src/Main.kt" to """package com.example.demo

import kotlinx.coroutines.delay

/**
 * Sample Kotlin source demonstrating CodeCraft syntax highlighting
 * and the Outline Symbols widget in the sidebar.
 */
data class BuildTarget(
    val name: String,
    val version: String,
    val isRelease: Boolean = false
)

class BuildPipeline(private val target: BuildTarget) {
    fun summarize(): String {
        val mode = if (target.isRelease) "RELEASE" else "DEBUG"
        return "[${'$'}{mode}] ${'$'}{target.name} v${'$'}{target.version}"
    }

    suspend fun runSteps(steps: List<String>): Result<Int> {
        steps.forEachIndexed { index, step ->
            println("Step ${'$'}{index + 1}/${'$'}{steps.size}: ${'$'}step")
            delay(150L)
        }
        return Result.success(steps.size)
    }
}

suspend fun main() {
    val target = BuildTarget(name = "CodeCraft", version = "1.0.0")
    val pipeline = BuildPipeline(target)
    println("Starting ${'$'}{pipeline.summarize()}")
    val result = pipeline.runSteps(listOf("Parse", "Compile", "Package APK"))
    println("Completed ${'$'}{result.getOrDefault(0)} build steps.")
}
""",
        "scripts/analytics.py" to """from dataclasses import dataclass
from typing import List


@dataclass
class MetricPoint:
    label: str
    value: float


def compute_moving_average(points: List[MetricPoint], window: int = 3) -> List[float]:
    \"\"\"Compute a simple moving average across metric values.\"\"\"
    if window <= 0:
        raise ValueError("window must be positive")
    values = [p.value for p in points]
    averages = []
    for idx in range(len(values)):
        start = max(0, idx - window + 1)
        chunk = values[start : idx + 1]
        averages.append(round(sum(chunk) / len(chunk), 2))
    return averages


if __name__ == "__main__":
    sample = [
        MetricPoint("Mon", 120.0),
        MetricPoint("Tue", 185.5),
        MetricPoint("Wed", 160.0),
        MetricPoint("Thu", 240.0),
    ]
    print("Moving averages:", compute_moving_average(sample, window=2))
""",
        "data/config.json" to """{
  "project": "Pulse Studio",
  "version": "1.0.0",
  "editor": {
    "theme": "tokyo_night",
    "tabSize": 2,
    "wordWrap": false,
    "lineNumbers": true
  },
  "targets": [
    {
      "name": "web",
      "entry": "index.html",
      "livePreview": true
    },
    {
      "name": "android",
      "minSdk": 24,
      "targetSdk": 37
    }
  ]
}
""",
        "scripts/demo.ts" to """interface Developer {
  name: string;
  languages: string[];
}

const dev: Developer = {
  name: "CodeCraft User",
  languages: ["TypeScript", "Python", "SQL", "Java", "C++", "PHP"]
};

function summarize(d: Developer): string {
  return `${'$'}{d.name} builds with ${'$'}{d.languages.join(", ")}`;
}

console.log(summarize(dev));
""",
        "queries/demo.sql" to """CREATE TABLE languages (
  id INTEGER PRIMARY KEY,
  name TEXT NOT NULL,
  paradigm TEXT NOT NULL,
  year INTEGER
);

INSERT INTO languages (name, paradigm, year) VALUES
  ('Python', 'Multi-paradigm', 1991),
  ('TypeScript', 'Typed JS', 2012),
  ('SQL', 'Declarative', 1974),
  ('Java', 'Object-oriented', 1995),
  ('C', 'Procedural', 1972),
  ('PHP', 'Server scripting', 1995);

SELECT name, paradigm, year
FROM languages
ORDER BY year ASC;
""",
        "src/Hello.java" to """public class Hello {
    public static void main(String[] args) {
        String app = "CodeCraft";
        System.out.println("Welcome to " + app + "!");
    }
}
""",
        "src/hello.c" to """#include <stdio.h>

int add(int a, int b) {
    return a + b;
}

int main(void) {
    printf("2 + 3 = %d\n", add(2, 3));
    return 0;
}
""",
        "src/hello.cpp" to """#include <iostream>
#include <string>

class Greeter {
public:
    explicit Greeter(std::string target) : target_(std::move(target)) {}
    void sayHello() const {
        std::cout << "Hello, " << target_ << "!" << std::endl;
    }
private:
    std::string target_;
};

int main() {
    Greeter greeter("CodeCraft");
    greeter.sayHello();
    return 0;
}
""",
        "src/index.php" to """<?php
${'$'}stack = ["HTML", "CSS", "JS", "PHP", "SQL"];

function formatList(array ${'$'}items): string {
    return implode(" • ", ${'$'}items);
}

echo "Ready with: " . formatList(${'$'}stack) . "\n";
?>
""",
        "README.md" to """# CodeCraft Workspace

Welcome to **CodeCraft**, a mobile IDE designed for fast editing on the go.

## Included Features
- **Syntax Highlighting** for Kotlin, Java, Python, JS/TS, HTML, CSS, JSON, XML, Markdown, SQL, C/C++, Shell, and YAML
- **File Explorer & Sidebar Widgets**: Tree view, global search, live symbol outline, code snippets, language stats chart, and settings
- **Live Preview**: Tap the **Play** button on `index.html`, `.js`, `.md`, or `.json` files
- **Console & Diagnostics**: Real `console.log`/`error` capture, JSON validation, and bracket balance checks
- **Find & Replace**: Supports case matching, regex, and jump-to-match
- **Code Formatting**: One-tap auto-indentation and JSON pretty-printing
- **Import / Export / Share**: Works directly with Android Storage Access Framework (zero storage permissions required)

## Quick Tips
1. Open the sidebar drawer to browse files, search across the project, or insert snippets.
2. Select text and tap `(`, `{`, `[`, or `"` on the symbol bar to **wrap** your selection.
3. Tap the language badge in the status bar to switch syntax highlighting mode anytime.
"""
    )
}
