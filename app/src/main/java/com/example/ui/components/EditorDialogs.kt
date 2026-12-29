package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ActiveDialog
import com.example.data.CodeLanguage
import com.example.data.FileNode
import com.example.ui.theme.EditorPalette
import com.example.ui.theme.JetBrainsMonoFontFamily

private val QuickTemplates = listOf(
    "HTML" to ("page.html" to "<!DOCTYPE html>\n<html lang=\"en\">\n<head>\n  <meta charset=\"UTF-8\">\n  <meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">\n  <title>New Page</title>\n</head>\n<body>\n  <h1>Hello World</h1>\n</body>\n</html>\n"),
    "CSS" to ("styles.css" to "body {\n  font-family: sans-serif;\n  margin: 0;\n  padding: 20px;\n}\n"),
    "JS" to ("script.js" to "console.log(\"Hello from JavaScript!\");\n"),
    "TS" to ("app.ts" to "interface User {\n  name: string;\n  score: number;\n}\n\nconst greet = (user: User): string => {\n  return `Hello, ${'$'}{user.name}! Score: ${'$'}{user.score}`;\n};\n\nconsole.log(greet({ name: \"CodeCraft\", score: 100 }));\n"),
    "JSON" to ("data.json" to "{\n  \"name\": \"codecraft\",\n  \"version\": \"1.0.0\",\n  \"enabled\": true\n}\n"),
    "MD" to ("notes.md" to "# Notes\n\n- First item\n- **Bold** and `inline code`\n"),
    "XML" to ("config.xml" to "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n<configuration>\n  <app name=\"CodeCraft\" version=\"1.0\" />\n</configuration>\n"),
    "Python" to ("main.py" to "def main():\n    items = [1, 2, 3, 4]\n    print(\"Sum:\", sum(items))\n\n\nif __name__ == \"__main__\":\n    main()\n"),
    "PHP" to ("index.php" to "<?php\n\$name = \"CodeCraft\";\nfunction greet(\$who) {\n    return \"Hello, \" . \$who . \"!\";\n}\necho greet(\$name) . \"\\n\";\n?>\n"),
    "Java" to ("Main.java" to "public class Main {\n    public static void main(String[] args) {\n        System.out.println(\"Hello from Java!\");\n    }\n}\n"),
    "C" to ("main.c" to "#include <stdio.h>\n\nint main(void) {\n    printf(\"Hello from C!\\n\");\n    return 0;\n}\n"),
    "C++" to ("main.cpp" to "#include <iostream>\n#include <vector>\n\nint main() {\n    std::vector<int> nums = {1, 2, 3, 4};\n    std::cout << \"Count: \" << nums.size() << std::endl;\n    return 0;\n}\n"),
    "C#" to ("Program.cs" to "using System;\n\npublic class Program\n{\n    public static void Main(string[] args)\n    {\n        Console.WriteLine(\"Hello from C#!\");\n    }\n}\n"),
    "Go" to ("main.go" to "package main\n\nimport \"fmt\"\n\nfunc main() {\n\tfmt.Println(\"Hello from Go!\")\n}\n"),
    "Rust" to ("main.rs" to "fn main() {\n    let name = \"CodeCraft\";\n    println!(\"Hello from Rust, {}!\", name);\n}\n"),
    "Ruby" to ("main.rb" to "def greet(name)\n  \"Hello from Ruby, #{name}!\"\nend\n\nputs greet(\"CodeCraft\")\n"),
    "Swift" to ("main.swift" to "import Foundation\n\nfunc greet(name: String) -> String {\n    return \"Hello from Swift, \\(name)!\"\n}\n\nprint(greet(name: \"CodeCraft\"))\n"),
    "Kotlin" to ("Solution.kt" to "fun main() {\n    println(\"Hello Kotlin!\")\n}\n"),
    "Dart" to ("main.dart" to "void main() {\n  final name = 'CodeCraft';\n  print('Hello from Dart, \$name!');\n}\n"),
    "SQL" to ("query.sql" to "CREATE TABLE users (\n  id INTEGER PRIMARY KEY,\n  name TEXT NOT NULL,\n  role TEXT\n);\n\nINSERT INTO users (name, role) VALUES ('Ada', 'Engineer'), ('Linus', 'Architect');\n\nSELECT * FROM users ORDER BY name;\n"),
    "Bash" to ("script.sh" to "#!/usr/bin/env bash\nset -euo pipefail\n\nNAME=\"CodeCraft\"\necho \"Hello from Bash, \$NAME!\"\n"),
    "YAML" to ("config.yaml" to "app:\n  name: CodeCraft\n  version: \"1.0.0\"\nfeatures:\n  - word-wrap\n  - autocomplete\n")
)

@Composable
fun EditorDialogHost(
    dialog: ActiveDialog?,
    activeLanguage: CodeLanguage?,
    onDismiss: () -> Unit,
    onCreateFile: (parentDir: String, name: String, content: String) -> Unit,
    onCreateFolder: (parentDir: String, name: String) -> Unit,
    onRenameNode: (FileNode, String) -> Unit,
    onDeleteNode: (FileNode) -> Unit,
    onGoToLine: (Int) -> Unit,
    onSelectLanguage: (CodeLanguage) -> Unit,
    onSaveAndCloseTab: (String) -> Unit,
    onDiscardAndCloseTab: (String) -> Unit,
    onResetWorkspace: () -> Unit
) {
    if (dialog == null) return
    val palette = EditorPalette

    when (dialog) {
        is ActiveDialog.NewFile -> {
            var name by remember { mutableStateOf("") }
            var templateContent by remember { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = onDismiss,
                containerColor = palette.panelBg,
                titleContentColor = palette.textPrimary,
                textContentColor = palette.textMuted,
                title = {
                    Text(if (dialog.parentDir.isEmpty()) "New File" else "New File in /${dialog.parentDir}")
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("File name (e.g. app.js)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("new_file_name_input")
                        )
                        Text("Quick templates:", fontSize = 11.5.sp, color = palette.textMuted)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            QuickTemplates.forEach { (label, pair) ->
                                FilterChip(
                                    selected = name == pair.first,
                                    onClick = {
                                        name = pair.first
                                        templateContent = pair.second
                                    },
                                    label = { Text(label, fontSize = 11.5.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = palette.accentContainer,
                                        selectedLabelColor = palette.accent
                                    )
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = { onCreateFile(dialog.parentDir, name, templateContent) },
                        enabled = name.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                        modifier = Modifier.testTag("confirm_new_file_button")
                    ) { Text("Create") }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss) { Text("Cancel", color = palette.textMuted) }
                }
            )
        }

        is ActiveDialog.NewFolder -> {
            var name by remember { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = onDismiss,
                containerColor = palette.panelBg,
                titleContentColor = palette.textPrimary,
                title = { Text("New Folder") },
                text = {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Folder name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("new_folder_name_input")
                    )
                },
                confirmButton = {
                    Button(
                        onClick = { onCreateFolder(dialog.parentDir, name) },
                        enabled = name.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent)
                    ) { Text("Create") }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss) { Text("Cancel", color = palette.textMuted) }
                }
            )
        }

        is ActiveDialog.Rename -> {
            var name by remember { mutableStateOf(dialog.node.name) }
            AlertDialog(
                onDismissRequest = onDismiss,
                containerColor = palette.panelBg,
                titleContentColor = palette.textPrimary,
                title = { Text("Rename ${if (dialog.node.isDirectory) "Folder" else "File"}") },
                text = {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("New name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                confirmButton = {
                    Button(
                        onClick = { onRenameNode(dialog.node, name) },
                        enabled = name.isNotBlank() && name != dialog.node.name,
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent)
                    ) { Text("Rename") }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss) { Text("Cancel", color = palette.textMuted) }
                }
            )
        }

        is ActiveDialog.DeleteConfirm -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                containerColor = palette.panelBg,
                titleContentColor = palette.textPrimary,
                textContentColor = palette.textMuted,
                title = { Text("Delete ${dialog.node.name}?") },
                text = {
                    Text(
                        if (dialog.node.isDirectory) "This permanently removes the folder and all files inside it."
                        else "This permanently deletes the file from your workspace."
                    )
                },
                confirmButton = {
                    Button(
                        onClick = { onDeleteNode(dialog.node) },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.error, contentColor = palette.onAccent)
                    ) { Text("Delete") }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss) { Text("Cancel", color = palette.textMuted) }
                }
            )
        }

        is ActiveDialog.GoToLine -> {
            var input by remember { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = onDismiss,
                containerColor = palette.panelBg,
                titleContentColor = palette.textPrimary,
                title = { Text("Go to Line") },
                text = {
                    OutlinedTextField(
                        value = input,
                        onValueChange = { v -> input = v.filter { it.isDigit() } },
                        label = { Text("Line number") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                confirmButton = {
                    Button(
                        onClick = { input.toIntOrNull()?.let(onGoToLine) },
                        enabled = input.toIntOrNull() != null,
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent)
                    ) { Text("Jump") }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss) { Text("Cancel", color = palette.textMuted) }
                }
            )
        }

        is ActiveDialog.LanguagePicker -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                containerColor = palette.panelBg,
                titleContentColor = palette.textPrimary,
                title = { Text("Syntax Mode") },
                text = {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(CodeLanguage.entries) { lang ->
                            val selected = lang == activeLanguage
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (selected) palette.accentContainer else palette.editorBg)
                                    .clickable { onSelectLanguage(lang) }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                LanguageBadge(language = lang)
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = lang.displayName,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 13.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (selected) palette.accent else palette.textPrimary
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = onDismiss) { Text("Close", color = palette.textMuted) }
                }
            )
        }

        is ActiveDialog.CloseDirtyTab -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                containerColor = palette.panelBg,
                titleContentColor = palette.textPrimary,
                textContentColor = palette.textMuted,
                title = { Text("Unsaved changes") },
                text = { Text("Save changes to ${dialog.name} before closing?") },
                confirmButton = {
                    Button(
                        onClick = { onSaveAndCloseTab(dialog.relativePath) },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent)
                    ) { Text("Save & Close") }
                },
                dismissButton = {
                    Row {
                        TextButton(onClick = { onDiscardAndCloseTab(dialog.relativePath) }) {
                            Text("Discard", color = palette.error)
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        TextButton(onClick = onDismiss) {
                            Text("Cancel", color = palette.textMuted)
                        }
                    }
                }
            )
        }

        is ActiveDialog.CommandPalette -> Unit

        is ActiveDialog.ResetWorkspaceConfirm -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                containerColor = palette.panelBg,
                titleContentColor = palette.textPrimary,
                textContentColor = palette.textMuted,
                title = { Text("Reset workspace?") },
                text = { Text("This restores the starter project files and deletes custom workspace files.") },
                confirmButton = {
                    Button(
                        onClick = onResetWorkspace,
                        colors = ButtonDefaults.buttonColors(containerColor = palette.error, contentColor = palette.onAccent)
                    ) { Text("Reset") }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss) { Text("Cancel", color = palette.textMuted) }
                }
            )
        }
    }
}
