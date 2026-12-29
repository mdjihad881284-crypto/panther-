package com.example.editor

import com.example.data.CodeLanguage
import com.example.data.CodeSnippet

object SnippetLibrary {
    val allSnippets: List<CodeSnippet> = listOf(
        CodeSnippet(
            id = "html_boilerplate",
            title = "HTML5 Starter",
            description = "Responsive viewport document shell",
            language = CodeLanguage.HTML,
            code = """<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>New Page</title>
</head>
<body>
  <h1>Hello CodeCraft</h1>
</body>
</html>"""
        ),
        CodeSnippet(
            id = "css_flex_center",
            title = "Flex Center",
            description = "Center children horizontally & vertically",
            language = CodeLanguage.CSS,
            code = """display: flex;
align-items: center;
justify-content: center;
gap: 12px;"""
        ),
        CodeSnippet(
            id = "js_fetch",
            title = "Fetch JSON",
            description = "Async fetch with error handling",
            language = CodeLanguage.JAVASCRIPT,
            code = """async function loadData(url) {
  try {
    const res = await fetch(url);
    if (!res.ok) throw new Error(`HTTP ${'$'}{res.status}`);
    return await res.json();
  } catch (err) {
    console.error("Load failed:", err.message);
    return null;
  }
}"""
        ),
        CodeSnippet(
            id = "js_log",
            title = "Console Debug",
            description = "Structured timestamped log call",
            language = CodeLanguage.JAVASCRIPT,
            code = """console.log("[debug]", { value });"""
        ),
        CodeSnippet(
            id = "kt_composable",
            title = "Compose Card",
            description = "Material 3 surface card snippet",
            language = CodeLanguage.KOTLIN,
            code = """@Composable
fun SampleCard(title: String) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
        }
    }
}"""
        ),
        CodeSnippet(
            id = "kt_coroutine",
            title = "Coroutine Try",
            description = "Safe runCatching async block",
            language = CodeLanguage.KOTLIN,
            code = """suspend fun fetchItem(): Result<String> = runCatching {
    "ready"
}"""
        ),
        CodeSnippet(
            id = "py_main",
            title = "Python Main",
            description = "Entry point guard with main()",
            language = CodeLanguage.PYTHON,
            code = """def main():
    print("Hello from Python!")


if __name__ == "__main__":
    main()"""
        ),
        CodeSnippet(
            id = "sql_query",
            title = "SQL Select Join",
            description = "Inner join with ordering & limit",
            language = CodeLanguage.SQL,
            code = """SELECT u.name, COUNT(o.id) AS total_orders
FROM users u
INNER JOIN orders o ON o.user_id = u.id
GROUP BY u.id, u.name
ORDER BY total_orders DESC
LIMIT 10;"""
        ),
        CodeSnippet(
            id = "json_obj",
            title = "JSON Config",
            description = "Basic key-value configuration object",
            language = CodeLanguage.JSON,
            code = """{
  "name": "my-app",
  "version": "1.0.0",
  "enabled": true
}"""
        ),
        CodeSnippet(
            id = "ts_interface",
            title = "TS Interface & Arrow",
            description = "Typed object & arrow helper",
            language = CodeLanguage.TYPESCRIPT,
            code = """interface Task {
  id: number;
  title: string;
  done: boolean;
}

const formatTask = (t: Task): string => `${'$'}{t.done ? "[x]" : "[ ]"} ${'$'}{t.title}`;"""
        ),
        CodeSnippet(
            id = "c_main",
            title = "C Main Program",
            description = "Standard stdio entry point",
            language = CodeLanguage.C,
            code = """#include <stdio.h>

int main(void) {
    printf("Hello, World!\n");
    return 0;
}"""
        ),
        CodeSnippet(
            id = "cpp_vector",
            title = "C++ Vector Loop",
            description = "Range-based loop with std::vector",
            language = CodeLanguage.CPP,
            code = """#include <iostream>
#include <vector>

int main() {
    std::vector<int> values = {10, 20, 30};
    for (int v : values) {
        std::cout << v << std::endl;
    }
    return 0;
}"""
        ),
        CodeSnippet(
            id = "java_class",
            title = "Java Main Class",
            description = "Standard public class entry point",
            language = CodeLanguage.JAVA,
            code = """public class Main {
    public static void main(String[] args) {
        System.out.println("Hello from Java!");
    }
}"""
        ),
        CodeSnippet(
            id = "php_api",
            title = "PHP JSON Response",
            description = "Structured array output with json_encode",
            language = CodeLanguage.PHP,
            code = """<?php
${'$'}payload = [
    "status" => "ok",
    "message" => "Hello from PHP"
];
echo json_encode(${'$'}payload, JSON_PRETTY_PRINT);
?>"""
        )
    )
}
