package com.example.editor

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.example.data.CodeLanguage

enum class CompletionKind(val badge: String) {
    EMMET("EMM"),
    SNIPPET("SNP"),
    PROPERTY("PRP"),
    VALUE("VAL"),
    FUNCTION("FN"),
    KEYWORD("KW"),
    SYMBOL("SYM")
}

data class CompletionItem(
    val trigger: String,
    val label: String,
    val detail: String,
    val insertText: String, // Uses '|' to mark final cursor position
    val kind: CompletionKind
)

data class CompletionState(
    val tokenStart: Int = 0,
    val tokenEnd: Int = 0,
    val prefix: String = "",
    val suggestions: List<CompletionItem> = emptyList(),
    val isDismissed: Boolean = false
) {
    val isVisible: Boolean get() = !isDismissed && suggestions.isNotEmpty()
}

object AutocompleteEngine {
    private val emmetClassRegex = Regex("""^([a-zA-Z][a-zA-Z0-9-]*)?\.([a-zA-Z_-][a-zA-Z0-9_-]*)$""")
    private val emmetIdRegex = Regex("""^([a-zA-Z][a-zA-Z0-9-]*)?#([a-zA-Z_-][a-zA-Z0-9_-]*)$""")
    private val identifierRegex = Regex("""\b[A-Za-z_][A-Za-z0-9_]{2,}\b""")

    private val htmlSnippets = listOf(
        CompletionItem("!", "HTML5 Boilerplate", "Full responsive HTML document", "<!DOCTYPE html>\n<html lang=\"en\">\n<head>\n  <meta charset=\"UTF-8\" />\n  <meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\" />\n  <title>Document</title>\n</head>\n<body>\n  |\n</body>\n</html>", CompletionKind.EMMET),
        CompletionItem("div", "<div></div>", "Division block element", "<div>|</div>", CompletionKind.EMMET),
        CompletionItem("div.", "div.class", "Div with class attribute", "<div class=\"|\"></div>", CompletionKind.EMMET),
        CompletionItem("p", "<p></p>", "Paragraph element", "<p>|</p>", CompletionKind.EMMET),
        CompletionItem("a", "<a href=\"\"></a>", "Anchor link", "<a href=\"|\">Link</a>", CompletionKind.EMMET),
        CompletionItem("img", "<img src=\"\" alt=\"\" />", "Image tag", "<img src=\"|\" alt=\"\" />", CompletionKind.EMMET),
        CompletionItem("btn", "<button></button>", "Button element", "<button type=\"button\">|</button>", CompletionKind.EMMET),
        CompletionItem("button", "<button></button>", "Button element", "<button type=\"button\">|</button>", CompletionKind.EMMET),
        CompletionItem("ul", "<ul><li></li></ul>", "Unordered list", "<ul>\n  <li>|</li>\n</ul>", CompletionKind.EMMET),
        CompletionItem("ol", "<ol><li></li></ol>", "Ordered list", "<ol>\n  <li>|</li>\n</ol>", CompletionKind.EMMET),
        CompletionItem("li", "<li></li>", "List item", "<li>|</li>", CompletionKind.EMMET),
        CompletionItem("h1", "<h1></h1>", "Heading 1", "<h1>|</h1>", CompletionKind.EMMET),
        CompletionItem("h2", "<h2></h2>", "Heading 2", "<h2>|</h2>", CompletionKind.EMMET),
        CompletionItem("h3", "<h3></h3>", "Heading 3", "<h3>|</h3>", CompletionKind.EMMET),
        CompletionItem("span", "<span></span>", "Inline span", "<span>|</span>", CompletionKind.EMMET),
        CompletionItem("input", "<input type=\"text\" />", "Input field", "<input type=\"text\" placeholder=\"|\" />", CompletionKind.EMMET),
        CompletionItem("form", "<form></form>", "HTML form", "<form action=\"#\">\n  |\n</form>", CompletionKind.EMMET),
        CompletionItem("label", "<label></label>", "Form label", "<label for=\"|\"></label>", CompletionKind.EMMET),
        CompletionItem("section", "<section></section>", "Section container", "<section>\n  |\n</section>", CompletionKind.EMMET),
        CompletionItem("header", "<header></header>", "Header landmark", "<header>\n  |\n</header>", CompletionKind.EMMET),
        CompletionItem("main", "<main></main>", "Main content area", "<main>\n  |\n</main>", CompletionKind.EMMET),
        CompletionItem("footer", "<footer></footer>", "Footer landmark", "<footer>\n  |\n</footer>", CompletionKind.EMMET),
        CompletionItem("nav", "<nav></nav>", "Navigation container", "<nav>\n  |\n</nav>", CompletionKind.EMMET),
        CompletionItem("table", "<table>...</table>", "Data table scaffold", "<table>\n  <thead>\n    <tr><th>|</th></tr>\n  </thead>\n  <tbody>\n    <tr><td></td></tr>\n  </tbody>\n</table>", CompletionKind.EMMET),
        CompletionItem("script", "<script></script>", "Inline script tag", "<script>\n  |\n</script>", CompletionKind.EMMET),
        CompletionItem("link", "<link rel=\"stylesheet\" />", "External CSS link", "<link rel=\"stylesheet\" href=\"|styles.css\" />", CompletionKind.EMMET),
        CompletionItem("style", "<style></style>", "Inline style block", "<style>\n  |\n</style>", CompletionKind.EMMET),
        CompletionItem("textarea", "<textarea></textarea>", "Multiline text input", "<textarea rows=\"4\" placeholder=\"|\"></textarea>", CompletionKind.EMMET),
        CompletionItem("card", "<div class=\"card\">", "Card wrapper block", "<div class=\"card\">\n  |\n</div>", CompletionKind.EMMET),
        CompletionItem("article", "<article></article>", "Article landmark", "<article>\n  |\n</article>", CompletionKind.EMMET),
        CompletionItem("aside", "<aside></aside>", "Sidebar aside", "<aside>\n  |\n</aside>", CompletionKind.EMMET),
        CompletionItem("body", "<body></body>", "Document body", "<body>\n  |\n</body>", CompletionKind.EMMET),
        CompletionItem("br", "<br />", "Line break", "<br />|", CompletionKind.EMMET),
        CompletionItem("canvas", "<canvas></canvas>", "Drawing canvas", "<canvas id=\"|\"></canvas>", CompletionKind.EMMET),
        CompletionItem("code", "<code></code>", "Inline code", "<code>|</code>", CompletionKind.EMMET),
        CompletionItem("em", "<em></em>", "Emphasized text", "<em>|</em>", CompletionKind.EMMET),
        CompletionItem("figure", "<figure></figure>", "Figure wrapper", "<figure>\n  |\n</figure>", CompletionKind.EMMET),
        CompletionItem("grid", "<div class=\"grid\">", "Grid container", "<div class=\"grid\">\n  |\n</div>", CompletionKind.EMMET),
        CompletionItem("head", "<head></head>", "Document head", "<head>\n  |\n</head>", CompletionKind.EMMET),
        CompletionItem("hr", "<hr />", "Horizontal rule", "<hr />|", CompletionKind.EMMET),
        CompletionItem("html", "<html></html>", "HTML root element", "<html lang=\"en\">\n  |\n</html>", CompletionKind.EMMET),
        CompletionItem("iframe", "<iframe></iframe>", "Embedded frame", "<iframe src=\"|\"></iframe>", CompletionKind.EMMET),
        CompletionItem("meta", "<meta />", "Metadata tag", "<meta name=\"|\" content=\"\" />", CompletionKind.EMMET),
        CompletionItem("option", "<option></option>", "Select option", "<option value=\"|\"></option>", CompletionKind.EMMET),
        CompletionItem("pre", "<pre></pre>", "Preformatted text", "<pre>|</pre>", CompletionKind.EMMET),
        CompletionItem("q", "<q></q>", "Inline quotation", "<q>|</q>", CompletionKind.EMMET),
        CompletionItem("row", "<div class=\"row\">", "Row container", "<div class=\"row\">\n  |\n</div>", CompletionKind.EMMET),
        CompletionItem("select", "<select></select>", "Dropdown select", "<select>\n  <option value=\"|\"></option>\n</select>", CompletionKind.EMMET),
        CompletionItem("strong", "<strong></strong>", "Bold strong text", "<strong>|</strong>", CompletionKind.EMMET),
        CompletionItem("svg", "<svg></svg>", "Scalable vector", "<svg viewBox=\"0 0 24 24\">\n  |\n</svg>", CompletionKind.EMMET),
        CompletionItem("title", "<title></title>", "Page title", "<title>|</title>", CompletionKind.EMMET),
        CompletionItem("video", "<video></video>", "Video player", "<video src=\"|\" controls></video>", CompletionKind.EMMET)
    )

    private val cssSnippets = listOf(
        CompletionItem("bg", "background-color: ;", "Background color property", "background-color: |;", CompletionKind.PROPERTY),
        CompletionItem("bgi", "background-image: url();", "Background image", "background-image: url(\"|\");", CompletionKind.PROPERTY),
        CompletionItem("background", "background: ;", "Background shorthand", "background: |;", CompletionKind.PROPERTY),
        CompletionItem("df", "display: flex;", "Enable Flexbox layout", "display: flex;", CompletionKind.PROPERTY),
        CompletionItem("dg", "display: grid;", "Enable CSS Grid layout", "display: grid;", CompletionKind.PROPERTY),
        CompletionItem("db", "display: block;", "Block display", "display: block;", CompletionKind.PROPERTY),
        CompletionItem("dn", "display: none;", "Hide element", "display: none;", CompletionKind.PROPERTY),
        CompletionItem("display", "display: ;", "Display mode", "display: |flex;", CompletionKind.PROPERTY),
        CompletionItem("jc", "justify-content: center;", "Center on main axis", "justify-content: center;", CompletionKind.PROPERTY),
        CompletionItem("jcsb", "justify-content: space-between;", "Space items evenly", "justify-content: space-between;", CompletionKind.PROPERTY),
        CompletionItem("ai", "align-items: center;", "Center on cross axis", "align-items: center;", CompletionKind.PROPERTY),
        CompletionItem("fd", "flex-direction: column;", "Vertical flex stack", "flex-direction: column;", CompletionKind.PROPERTY),
        CompletionItem("flex", "Flexbox Center Block", "display: flex + center", "display: flex;\nalign-items: center;\njustify-content: center;\ngap: |12px;", CompletionKind.SNIPPET),
        CompletionItem("grid", "grid-template-columns: ;", "CSS Grid columns", "grid-template-columns: repeat(|3, 1fr);", CompletionKind.PROPERTY),
        CompletionItem("m", "margin: ;", "Outer spacing", "margin: |;", CompletionKind.PROPERTY),
        CompletionItem("margin", "margin: ;", "Outer spacing", "margin: |0;", CompletionKind.PROPERTY),
        CompletionItem("p", "padding: ;", "Inner spacing", "padding: |;", CompletionKind.PROPERTY),
        CompletionItem("padding", "padding: ;", "Inner spacing", "padding: |12px;", CompletionKind.PROPERTY),
        CompletionItem("br", "border-radius: ;", "Rounded corners", "border-radius: |12px;", CompletionKind.PROPERTY),
        CompletionItem("bd", "border: 1px solid ;", "Solid border", "border: 1px solid |;", CompletionKind.PROPERTY),
        CompletionItem("border", "border: 1px solid ;", "Border shorthand", "border: 1px solid |;", CompletionKind.PROPERTY),
        CompletionItem("bs", "box-shadow: ;", "Elevation shadow", "box-shadow: 0 8px 24px rgba(0, 0, 0, 0.25);", CompletionKind.PROPERTY),
        CompletionItem("box-sizing", "box-sizing: border-box;", "Box sizing model", "box-sizing: border-box;", CompletionKind.PROPERTY),
        CompletionItem("w", "width: ;", "Element width", "width: |;", CompletionKind.PROPERTY),
        CompletionItem("width", "width: ;", "Element width", "width: |100%;", CompletionKind.PROPERTY),
        CompletionItem("h", "height: ;", "Element height", "height: |;", CompletionKind.PROPERTY),
        CompletionItem("height", "height: ;", "Element height", "height: |100vh;", CompletionKind.PROPERTY),
        CompletionItem("c", "color: ;", "Text color", "color: |;", CompletionKind.PROPERTY),
        CompletionItem("color", "color: ;", "Text color", "color: |#ffffff;", CompletionKind.PROPERTY),
        CompletionItem("cursor", "cursor: pointer;", "Cursor style", "cursor: pointer;", CompletionKind.PROPERTY),
        CompletionItem("fs", "font-size: ;", "Font size", "font-size: |14px;", CompletionKind.PROPERTY),
        CompletionItem("fw", "font-weight: ;", "Font weight", "font-weight: |600;", CompletionKind.PROPERTY),
        CompletionItem("ff", "font-family: ;", "Font family", "font-family: |sans-serif;", CompletionKind.PROPERTY),
        CompletionItem("gap", "gap: ;", "Flex/grid gap", "gap: |12px;", CompletionKind.PROPERTY),
        CompletionItem("lh", "line-height: ;", "Line height", "line-height: |1.5;", CompletionKind.PROPERTY),
        CompletionItem("pos", "position: relative;", "Relative positioning", "position: relative;", CompletionKind.PROPERTY),
        CompletionItem("poa", "position: absolute;", "Absolute positioning", "position: absolute;", CompletionKind.PROPERTY),
        CompletionItem("overflow", "overflow: hidden;", "Overflow clipping", "overflow: |hidden;", CompletionKind.PROPERTY),
        CompletionItem("op", "opacity: ;", "Element opacity", "opacity: |1;", CompletionKind.PROPERTY),
        CompletionItem("ta", "text-align: center;", "Text alignment", "text-align: |center;", CompletionKind.PROPERTY),
        CompletionItem("td", "text-decoration: none;", "Text decoration", "text-decoration: |none;", CompletionKind.PROPERTY),
        CompletionItem("tr", "transition: all 0.2s ease;", "Smooth CSS transition", "transition: all 0.2s ease;", CompletionKind.PROPERTY),
        CompletionItem("transform", "transform: ;", "Element transform", "transform: |scale(1.02);", CompletionKind.PROPERTY),
        CompletionItem("zi", "z-index: ;", "Stack order", "z-index: |10;", CompletionKind.PROPERTY)
    )

    private val jsTsSnippets = listOf(
        CompletionItem("clg", "console.log()", "Print log to Console", "console.log(|);", CompletionKind.SNIPPET),
        CompletionItem("cle", "console.error()", "Print error to Console", "console.error(|);", CompletionKind.SNIPPET),
        CompletionItem("clw", "console.warn()", "Print warning to Console", "console.warn(|);", CompletionKind.SNIPPET),
        CompletionItem("fn", "function name() {}", "Function declaration", "function |name() {\n  \n}", CompletionKind.SNIPPET),
        CompletionItem("afn", "const name = () => {}", "Arrow function", "const |name = () => {\n  \n};", CompletionKind.SNIPPET),
        CompletionItem("if", "if () {}", "If condition block", "if (|) {\n  \n}", CompletionKind.SNIPPET),
        CompletionItem("ife", "if () {} else {}", "If / Else block", "if (|) {\n  \n} else {\n  \n}", CompletionKind.SNIPPET),
        CompletionItem("for", "for (let i = 0; ...)", "Classic for loop", "for (let i = 0; i < |arr.length; i++) {\n  \n}", CompletionKind.SNIPPET),
        CompletionItem("forof", "for (const item of ...)", "For-of loop", "for (const item of |items) {\n  \n}", CompletionKind.SNIPPET),
        CompletionItem("fore", ".forEach(() => {})", "Array forEach loop", ".forEach((item) => {\n  |\n});", CompletionKind.SNIPPET),
        CompletionItem("try", "try {} catch (err) {}", "Try / Catch block", "try {\n  |\n} catch (err) {\n  console.error(err);\n}", CompletionKind.SNIPPET),
        CompletionItem("imp", "import { } from \"\"", "ES module import", "import { | } from \"\";", CompletionKind.SNIPPET),
        CompletionItem("exp", "export default", "Default export", "export default |;", CompletionKind.KEYWORD),
        CompletionItem("fetch", "fetch().then()", "Async fetch JSON", "const res = await fetch(\"|\");\nconst data = await res.json();", CompletionKind.SNIPPET),
        CompletionItem("qs", "document.querySelector()", "Select DOM element", "document.querySelector(\"|\")", CompletionKind.FUNCTION),
        CompletionItem("gi", "document.getElementById()", "Get DOM element by ID", "document.getElementById(\"|\")", CompletionKind.FUNCTION),
        CompletionItem("ael", "addEventListener()", "Attach event listener", "addEventListener(\"click\", (e) => {\n  |\n});", CompletionKind.FUNCTION),
        CompletionItem("set", "setTimeout(() => {}, ms)", "Delayed callback", "setTimeout(() => {\n  |\n}, 1000);", CompletionKind.FUNCTION),
        CompletionItem("cls", "class Name {}", "Class declaration", "class |Name {\n  constructor() {\n    \n  }\n}", CompletionKind.SNIPPET),
        CompletionItem("int", "interface Name {}", "TypeScript interface", "interface |Name {\n  id: number;\n}", CompletionKind.SNIPPET),
        CompletionItem("type", "type Name = ...", "TypeScript type alias", "type |Name = string;", CompletionKind.SNIPPET),
        CompletionItem("const", "const name = ", "Block-scoped constant", "const | = ;", CompletionKind.KEYWORD),
        CompletionItem("let", "let name = ", "Mutable variable", "let | = ;", CompletionKind.KEYWORD),
        CompletionItem("return", "return ;", "Return value", "return |;", CompletionKind.KEYWORD),
        CompletionItem("async", "async function () {}", "Async function", "async function |name() {\n  \n}", CompletionKind.SNIPPET)
    )

    private val pythonSnippets = listOf(
        CompletionItem("print", "print()", "Print to output", "print(|)", CompletionKind.FUNCTION),
        CompletionItem("def", "def func():", "Function definition", "def |func_name():\n    pass", CompletionKind.SNIPPET),
        CompletionItem("class", "class Name:", "Class with __init__", "class |ClassName:\n    def __init__(self):\n        pass", CompletionKind.SNIPPET),
        CompletionItem("if", "if condition:", "If branch", "if |:\n    ", CompletionKind.SNIPPET),
        CompletionItem("ife", "if / else:", "If / Else block", "if |:\n    \nelse:\n    ", CompletionKind.SNIPPET),
        CompletionItem("ifm", "if __name__ == \"__main__\":", "Script entry guard", "if __name__ == \"__main__\":\n    |main()", CompletionKind.SNIPPET),
        CompletionItem("for", "for item in items:", "For-in loop", "for item in |:\n    ", CompletionKind.SNIPPET),
        CompletionItem("while", "while condition:", "While loop", "while |:\n    ", CompletionKind.SNIPPET),
        CompletionItem("try", "try / except:", "Exception handling", "try:\n    |\nexcept Exception as e:\n    print(e)", CompletionKind.SNIPPET),
        CompletionItem("imp", "import module", "Import module", "import |", CompletionKind.KEYWORD),
        CompletionItem("from", "from mod import name", "Selective import", "from | import ", CompletionKind.KEYWORD),
        CompletionItem("main", "def main(): + guard", "Python main scaffold", "def main():\n    |\n\nif __name__ == \"__main__\":\n    main()", CompletionKind.SNIPPET)
    )

    private val cSnippets = listOf(
        CompletionItem("#include", "#include <stdio.h>", "Standard I/O header", "#include <stdio.h>\n|", CompletionKind.SNIPPET),
        CompletionItem("inc", "#include <stdio.h>", "Include stdio header", "#include <stdio.h>\n|", CompletionKind.SNIPPET),
        CompletionItem("main", "int main(void) {}", "C program entry point", "int main(void) {\n    |\n    return 0;\n}", CompletionKind.SNIPPET),
        CompletionItem("printf", "printf(\"\\n\");", "Formatted print", "printf(\"|\\n\");", CompletionKind.FUNCTION),
        CompletionItem("pf", "printf(\"\\n\");", "Formatted print", "printf(\"|\\n\");", CompletionKind.FUNCTION),
        CompletionItem("if", "if () {}", "If condition", "if (|) {\n    \n}", CompletionKind.SNIPPET),
        CompletionItem("for", "for (int i = 0; ...)", "For loop", "for (int i = 0; i < |n; i++) {\n    \n}", CompletionKind.SNIPPET),
        CompletionItem("while", "while () {}", "While loop", "while (|) {\n    \n}", CompletionKind.SNIPPET),
        CompletionItem("struct", "struct Name {};", "Struct definition", "struct |Name {\n    \n};", CompletionKind.SNIPPET)
    )

    private val cppSnippets = listOf(
        CompletionItem("#include", "#include <iostream>", "I/O stream header", "#include <iostream>\n|", CompletionKind.SNIPPET),
        CompletionItem("inc", "#include <iostream>", "Include iostream header", "#include <iostream>\n|", CompletionKind.SNIPPET),
        CompletionItem("main", "int main() {}", "C++ entry point", "int main() {\n    |\n    return 0;\n}", CompletionKind.SNIPPET),
        CompletionItem("cout", "std::cout << ... << endl;", "Print to stdout", "std::cout << | << std::endl;", CompletionKind.SNIPPET),
        CompletionItem("vec", "std::vector<T>", "Dynamic array vector", "std::vector<|int> ", CompletionKind.SNIPPET),
        CompletionItem("class", "class Name {};", "C++ class declaration", "class |Name {\npublic:\n    \n};", CompletionKind.SNIPPET),
        CompletionItem("for", "for (int i = 0; ...)", "For loop", "for (int i = 0; i < |n; i++) {\n    \n}", CompletionKind.SNIPPET),
        CompletionItem("if", "if () {}", "If condition", "if (|) {\n    \n}", CompletionKind.SNIPPET)
    )

    private val javaSnippets = listOf(
        CompletionItem("main", "public static void main", "Java entry point", "public static void main(String[] args) {\n    |\n}", CompletionKind.SNIPPET),
        CompletionItem("sout", "System.out.println();", "Print line to stdout", "System.out.println(|);", CompletionKind.SNIPPET),
        CompletionItem("print", "System.out.println();", "Print line to stdout", "System.out.println(|);", CompletionKind.SNIPPET),
        CompletionItem("class", "public class Main {}", "Class declaration", "public class |Main {\n    \n}", CompletionKind.SNIPPET),
        CompletionItem("if", "if () {}", "If condition", "if (|) {\n    \n}", CompletionKind.SNIPPET),
        CompletionItem("for", "for (int i = 0; ...)", "For loop", "for (int i = 0; i < |n; i++) {\n    \n}", CompletionKind.SNIPPET),
        CompletionItem("try", "try {} catch (Exception e)", "Try / Catch block", "try {\n    |\n} catch (Exception e) {\n    e.printStackTrace();\n}", CompletionKind.SNIPPET)
    )

    private val phpSnippets = listOf(
        CompletionItem("php", "<?php ... ?>", "PHP script block", "<?php\n|\n?>", CompletionKind.SNIPPET),
        CompletionItem("echo", "echo ...;", "Output text", "echo |;", CompletionKind.KEYWORD),
        CompletionItem("fn", "function name() {}", "PHP function", "function |name() {\n    \n}", CompletionKind.SNIPPET),
        CompletionItem("if", "if () {}", "If condition", "if (|) {\n    \n}", CompletionKind.SNIPPET),
        CompletionItem("foreach", "foreach (\$arr as \$item)", "Loop array items", "foreach (\$|items as \$item) {\n    \n}", CompletionKind.SNIPPET),
        CompletionItem("for", "for (\$i = 0; ...)", "For loop", "for (\$i = 0; \$i < |\$count; \$i++) {\n    \n}", CompletionKind.SNIPPET),
        CompletionItem("class", "class Name {}", "PHP class", "class |Name {\n    \n}", CompletionKind.SNIPPET),
        CompletionItem("json", "echo json_encode();", "JSON API output", "echo json_encode(|, JSON_PRETTY_PRINT);", CompletionKind.FUNCTION)
    )

    private val sqlSnippets = listOf(
        CompletionItem("sel", "SELECT * FROM table;", "Select query", "SELECT * FROM |;", CompletionKind.SNIPPET),
        CompletionItem("select", "SELECT ... FROM ...;", "Select columns", "SELECT | FROM ;", CompletionKind.KEYWORD),
        CompletionItem("cre", "CREATE TABLE ...", "Create new table", "CREATE TABLE | (\n  id INTEGER PRIMARY KEY,\n  name TEXT NOT NULL\n);", CompletionKind.SNIPPET),
        CompletionItem("ins", "INSERT INTO ...", "Insert row", "INSERT INTO | () VALUES ();", CompletionKind.SNIPPET),
        CompletionItem("upd", "UPDATE ... SET ...", "Update rows", "UPDATE | SET  WHERE id = 1;", CompletionKind.SNIPPET),
        CompletionItem("del", "DELETE FROM ...", "Delete rows", "DELETE FROM | WHERE id = 1;", CompletionKind.SNIPPET),
        CompletionItem("join", "INNER JOIN ... ON ...", "Inner table join", "INNER JOIN | ON a.id = b.a_id", CompletionKind.KEYWORD)
    )

    private val kotlinSnippets = listOf(
        CompletionItem("fun", "fun name() {}", "Function declaration", "fun |name() {\n    \n}", CompletionKind.SNIPPET),
        CompletionItem("main", "fun main() {}", "Kotlin entry point", "fun main() {\n    |\n}", CompletionKind.SNIPPET),
        CompletionItem("pr", "println()", "Print line", "println(|)", CompletionKind.FUNCTION),
        CompletionItem("print", "println()", "Print line", "println(|)", CompletionKind.FUNCTION),
        CompletionItem("class", "class Name {}", "Class declaration", "class |Name {\n    \n}", CompletionKind.SNIPPET),
        CompletionItem("data", "data class Name()", "Data class", "data class |Name(val id: Int)", CompletionKind.SNIPPET),
        CompletionItem("comp", "@Composable fun", "Compose function", "@Composable\nfun |Name() {\n    \n}", CompletionKind.SNIPPET),
        CompletionItem("if", "if () {}", "If condition", "if (|) {\n    \n}", CompletionKind.SNIPPET),
        CompletionItem("when", "when () {}", "When expression", "when (|) {\n    else -> Unit\n}", CompletionKind.SNIPPET)
    )

    private val csharpSnippets = listOf(
        CompletionItem("cw", "Console.WriteLine();", "Print line to stdout", "Console.WriteLine(|);", CompletionKind.SNIPPET),
        CompletionItem("print", "Console.WriteLine();", "Print line to stdout", "Console.WriteLine(|);", CompletionKind.SNIPPET),
        CompletionItem("main", "static void Main()", "C# entry point", "static void Main(string[] args)\n{\n    |\n}", CompletionKind.SNIPPET),
        CompletionItem("class", "public class Name {}", "Class declaration", "public class |Name\n{\n    \n}", CompletionKind.SNIPPET),
        CompletionItem("ns", "namespace Name {}", "Namespace block", "namespace |App\n{\n    \n}", CompletionKind.SNIPPET),
        CompletionItem("if", "if () {}", "If condition", "if (|)\n{\n    \n}", CompletionKind.SNIPPET),
        CompletionItem("for", "for (int i = 0; ...)", "For loop", "for (int i = 0; i < |n; i++)\n{\n    \n}", CompletionKind.SNIPPET),
        CompletionItem("foreach", "foreach (var item in ...)", "Foreach loop", "foreach (var item in |items)\n{\n    \n}", CompletionKind.SNIPPET),
        CompletionItem("try", "try {} catch (Exception ex)", "Try / Catch block", "try\n{\n    |\n}\ncatch (Exception ex)\n{\n    Console.WriteLine(ex.Message);\n}", CompletionKind.SNIPPET)
    )

    private val goSnippets = listOf(
        CompletionItem("pkg", "package main", "Main package header", "package main\n\nimport \"fmt\"\n\nfunc main() {\n\t|\n}", CompletionKind.SNIPPET),
        CompletionItem("main", "func main() {}", "Go entry point", "func main() {\n\t|\n}", CompletionKind.SNIPPET),
        CompletionItem("fp", "fmt.Println()", "Print line", "fmt.Println(|)", CompletionKind.FUNCTION),
        CompletionItem("print", "fmt.Println()", "Print line", "fmt.Println(|)", CompletionKind.FUNCTION),
        CompletionItem("fn", "func name() {}", "Function declaration", "func |name() {\n\t\n}", CompletionKind.SNIPPET),
        CompletionItem("if", "if cond {}", "If block", "if | {\n\t\n}", CompletionKind.SNIPPET),
        CompletionItem("iferr", "if err != nil {}", "Error guard", "if err != nil {\n\treturn |err\n}", CompletionKind.SNIPPET),
        CompletionItem("for", "for i := 0; ... {}", "For loop", "for i := 0; i < |n; i++ {\n\t\n}", CompletionKind.SNIPPET),
        CompletionItem("forr", "for _, v := range ...", "Range loop", "for _, v := range |items {\n\t\n}", CompletionKind.SNIPPET),
        CompletionItem("struct", "type Name struct {}", "Struct definition", "type |Name struct {\n\t\n}", CompletionKind.SNIPPET)
    )

    private val rustSnippets = listOf(
        CompletionItem("main", "fn main() {}", "Rust entry point", "fn main() {\n    |\n}", CompletionKind.SNIPPET),
        CompletionItem("fn", "fn name() {}", "Function declaration", "fn |name() {\n    \n}", CompletionKind.SNIPPET),
        CompletionItem("pr", "println!(\"\");", "Print line macro", "println!(\"|\");", CompletionKind.FUNCTION),
        CompletionItem("print", "println!(\"\");", "Print line macro", "println!(\"|\");", CompletionKind.FUNCTION),
        CompletionItem("let", "let name = ;", "Immutable binding", "let | = ;", CompletionKind.KEYWORD),
        CompletionItem("letm", "let mut name = ;", "Mutable binding", "let mut | = ;", CompletionKind.KEYWORD),
        CompletionItem("if", "if cond {}", "If block", "if | {\n    \n}", CompletionKind.SNIPPET),
        CompletionItem("for", "for x in iter {}", "For-in loop", "for x in |items {\n    \n}", CompletionKind.SNIPPET),
        CompletionItem("match", "match val {}", "Match expression", "match | {\n    _ => (),\n}", CompletionKind.SNIPPET),
        CompletionItem("struct", "struct Name {}", "Struct definition", "struct |Name {\n    \n}", CompletionKind.SNIPPET)
    )

    private val rubySnippets = listOf(
        CompletionItem("puts", "puts \"\"", "Print line to stdout", "puts |", CompletionKind.FUNCTION),
        CompletionItem("print", "puts \"\"", "Print line to stdout", "puts |", CompletionKind.FUNCTION),
        CompletionItem("def", "def name ... end", "Method definition", "def |name\n  \nend", CompletionKind.SNIPPET),
        CompletionItem("class", "class Name ... end", "Class definition", "class |Name\n  def initialize\n    \n  end\nend", CompletionKind.SNIPPET),
        CompletionItem("if", "if cond ... end", "If block", "if |\n  \nend", CompletionKind.SNIPPET),
        CompletionItem("each", ".each do |item|", "Iterate collection", ".each do |item|\n  |\nend", CompletionKind.SNIPPET),
        CompletionItem("for", "for x in items ... end", "For loop", "for item in |items\n  \nend", CompletionKind.SNIPPET),
        CompletionItem("req", "require \"\"", "Require library", "require \"|\"", CompletionKind.KEYWORD)
    )

    private val swiftSnippets = listOf(
        CompletionItem("print", "print()", "Print to stdout", "print(|)", CompletionKind.FUNCTION),
        CompletionItem("func", "func name() {}", "Function declaration", "func |name() {\n    \n}", CompletionKind.SNIPPET),
        CompletionItem("struct", "struct Name {}", "Struct definition", "struct |Name {\n    \n}", CompletionKind.SNIPPET),
        CompletionItem("class", "class Name {}", "Class definition", "class |Name {\n    \n}", CompletionKind.SNIPPET),
        CompletionItem("let", "let name = ", "Constant binding", "let | = ", CompletionKind.KEYWORD),
        CompletionItem("var", "var name = ", "Variable binding", "var | = ", CompletionKind.KEYWORD),
        CompletionItem("if", "if cond {}", "If block", "if | {\n    \n}", CompletionKind.SNIPPET),
        CompletionItem("guard", "guard let ... else {}", "Guard unwrap", "guard let |val = optional else {\n    return\n}", CompletionKind.SNIPPET),
        CompletionItem("for", "for item in items {}", "For-in loop", "for item in |items {\n    \n}", CompletionKind.SNIPPET)
    )

    private val dartSnippets = listOf(
        CompletionItem("main", "void main() {}", "Dart entry point", "void main() {\n  |\n}", CompletionKind.SNIPPET),
        CompletionItem("print", "print();", "Print to stdout", "print(|);", CompletionKind.FUNCTION),
        CompletionItem("class", "class Name {}", "Class declaration", "class |Name {\n  \n}", CompletionKind.SNIPPET),
        CompletionItem("fn", "void name() {}", "Function declaration", "void |name() {\n  \n}", CompletionKind.SNIPPET),
        CompletionItem("if", "if () {}", "If condition", "if (|) {\n  \n}", CompletionKind.SNIPPET),
        CompletionItem("for", "for (final item in ...)", "For-in loop", "for (final item in |items) {\n  \n}", CompletionKind.SNIPPET),
        CompletionItem("try", "try {} catch (e) {}", "Try / Catch block", "try {\n  |\n} catch (e) {\n  print(e);\n}", CompletionKind.SNIPPET),
        CompletionItem("async", "Future<void> name() async", "Async function", "Future<void> |name() async {\n  \n}", CompletionKind.SNIPPET)
    )

    private val bashSnippets = listOf(
        CompletionItem("shebang", "#!/usr/bin/env bash", "Bash script header", "#!/usr/bin/env bash\nset -euo pipefail\n\n|", CompletionKind.SNIPPET),
        CompletionItem("echo", "echo \"\"", "Print text", "echo \"|\"", CompletionKind.FUNCTION),
        CompletionItem("if", "if [ ... ]; then ... fi", "If condition", "if [ | ]; then\n  \nfi", CompletionKind.SNIPPET),
        CompletionItem("for", "for item in ...; do", "For loop", "for item in |*; do\n  echo \"\$item\"\ndone", CompletionKind.SNIPPET),
        CompletionItem("while", "while ...; do ... done", "While loop", "while [ | ]; do\n  \ndone", CompletionKind.SNIPPET),
        CompletionItem("fn", "name() { ... }", "Shell function", "|name() {\n  \n}", CompletionKind.SNIPPET),
        CompletionItem("case", "case \$x in ... esac", "Case switch", "case \"\$|var\" in\n  *)\n    ;;\nesac", CompletionKind.SNIPPET)
    )

    private val yamlSnippets = listOf(
        CompletionItem("kv", "key: value", "Key-value pair", "|key: value", CompletionKind.PROPERTY),
        CompletionItem("list", "- item", "List entry", "- |", CompletionKind.SNIPPET),
        CompletionItem("svc", "service block", "Service config template", "|app:\n  image: nginx:latest\n  ports:\n    - \"8080:80\"", CompletionKind.SNIPPET),
        CompletionItem("env", "env list", "Environment entries", "env:\n  - name: |KEY\n    value: \"\"", CompletionKind.SNIPPET),
        CompletionItem("job", "CI job block", "Workflow job block", "|build:\n  runs-on: ubuntu-latest\n  steps:\n    - uses: actions/checkout@v4", CompletionKind.SNIPPET)
    )

    private val jsonSnippets = listOf(
        CompletionItem("obj", "{ \"key\": \"value\" }", "JSON object", "{\n  \"|\": \"\"\n}", CompletionKind.SNIPPET),
        CompletionItem("arr", "[ ]", "JSON array", "[\n  |\n]", CompletionKind.SNIPPET),
        CompletionItem("kv", "\"key\": \"value\"", "String property", "\"|\": \"\"", CompletionKind.PROPERTY),
        CompletionItem("num", "\"key\": 0", "Number property", "\"|\": 0", CompletionKind.PROPERTY),
        CompletionItem("bool", "\"key\": true", "Boolean property", "\"|\": true", CompletionKind.PROPERTY)
    )

    private val markdownSnippets = listOf(
        CompletionItem("h1", "# Heading 1", "Top-level heading", "# |", CompletionKind.SNIPPET),
        CompletionItem("h2", "## Heading 2", "Section heading", "## |", CompletionKind.SNIPPET),
        CompletionItem("code", "``` code block ```", "Fenced code block", "```|\n\n```", CompletionKind.SNIPPET),
        CompletionItem("link", "[text](url)", "Markdown link", "[|label](https://)", CompletionKind.SNIPPET),
        CompletionItem("tbl", "| Col | Col |", "Markdown table", "| | Header |\n| --- | --- |\n| Cell | Cell |", CompletionKind.SNIPPET)
    )

    fun computeSuggestions(value: TextFieldValue, language: CodeLanguage): CompletionState {
        // Only suggest when cursor is collapsed (not actively selecting text)
        if (!value.selection.collapsed) return CompletionState()
        val text = value.text
        val cursor = value.selection.start.coerceIn(0, text.length)
        if (cursor == 0) return CompletionState()

        val effectiveLanguage = detectEffectiveLanguage(text, cursor, language)
        if (effectiveLanguage == CodeLanguage.CSS) {
            val cssStartOffset = if (language == CodeLanguage.HTML) {
                val before = text.substring(0, cursor)
                val lastStyleOpen = before.lastIndexOf("<style", ignoreCase = true)
                val gt = if (lastStyleOpen >= 0) before.indexOf('>', startIndex = lastStyleOpen) else -1
                if (gt in 0 until cursor) gt + 1 else 0
            } else {
                0
            }
            return computeCssSuggestions(text, cursor, cssStartOffset)
        }

        // Extract token right before cursor allowing letters, digits, _, -, ., #, !
        var start = cursor
        while (start > 0) {
            val ch = text[start - 1]
            if (ch.isLetterOrDigit() || ch == '_' || ch == '-' || ch == '.' || ch == '#' || ch == '!') {
                start--
            } else {
                break
            }
        }
        val prefix = text.substring(start, cursor)
        if (prefix.isEmpty()) return CompletionState()

        val lower = prefix.lowercase()
        val results = mutableListOf<CompletionItem>()

        // Dynamic Emmet expander for HTML (e.g. div.box, .card, #hero, section#main)
        if (effectiveLanguage == CodeLanguage.HTML || effectiveLanguage == CodeLanguage.XML) {
            emmetClassRegex.matchEntire(prefix)?.let { m ->
                val tag = m.groupValues[1].ifEmpty { "div" }
                val cls = m.groupValues[2]
                results += CompletionItem(
                    trigger = prefix,
                    label = "<$tag class=\"$cls\"></$tag>",
                    detail = "Emmet expand class",
                    insertText = "<$tag class=\"$cls\">|</$tag>",
                    kind = CompletionKind.EMMET
                )
            }
            emmetIdRegex.matchEntire(prefix)?.let { m ->
                val tag = m.groupValues[1].ifEmpty { "div" }
                val id = m.groupValues[2]
                results += CompletionItem(
                    trigger = prefix,
                    label = "<$tag id=\"$id\"></$tag>",
                    detail = "Emmet expand id",
                    insertText = "<$tag id=\"$id\">|</$tag>",
                    kind = CompletionKind.EMMET
                )
            }
        }

        // Language-specific snippets & abbreviations
        val bank = when (effectiveLanguage) {
            CodeLanguage.HTML, CodeLanguage.XML -> htmlSnippets
            CodeLanguage.CSS -> cssSnippets
            CodeLanguage.JAVASCRIPT, CodeLanguage.TYPESCRIPT -> jsTsSnippets
            CodeLanguage.JSON -> jsonSnippets
            CodeLanguage.PYTHON -> pythonSnippets
            CodeLanguage.C -> cSnippets
            CodeLanguage.CPP -> cppSnippets
            CodeLanguage.CSHARP -> csharpSnippets
            CodeLanguage.GO -> goSnippets
            CodeLanguage.RUST -> rustSnippets
            CodeLanguage.RUBY -> rubySnippets
            CodeLanguage.SWIFT -> swiftSnippets
            CodeLanguage.DART -> dartSnippets
            CodeLanguage.JAVA -> javaSnippets
            CodeLanguage.PHP -> phpSnippets
            CodeLanguage.SQL -> sqlSnippets
            CodeLanguage.KOTLIN -> kotlinSnippets
            CodeLanguage.BASH -> bashSnippets
            CodeLanguage.YAML -> yamlSnippets
            CodeLanguage.MARKDOWN -> markdownSnippets
            else -> emptyList()
        }

        // Match exact trigger first, then prefix match
        val exactMatches = bank.filter { it.trigger.lowercase() == lower }
        val prefixMatches = bank.filter {
            it.trigger.lowercase().startsWith(lower) && it.trigger.lowercase() != lower
        }
        results.addAll(exactMatches)
        results.addAll(prefixMatches)

        // Document symbol autocomplete (variables, functions, classes already in the file)
        if (prefix.isNotEmpty() && prefix.all { it.isLetterOrDigit() || it == '_' }) {
            val existingTriggers = results.map { it.trigger.lowercase() }.toSet()
            val words = identifierRegex.findAll(text)
                .map { it.value }
                .filter { it.lowercase().startsWith(lower) && it != prefix && it.lowercase() !in existingTriggers }
                .distinct()
                .take(5)
            words.forEach { w ->
                results += CompletionItem(
                    trigger = w,
                    label = w,
                    detail = "From current file",
                    insertText = "$w|",
                    kind = CompletionKind.SYMBOL
                )
            }
        }

        if (results.isEmpty()) return CompletionState()
        return CompletionState(
            tokenStart = start,
            tokenEnd = cursor,
            prefix = prefix,
            suggestions = results.distinctBy { it.trigger.lowercase() + "|" + it.label }.take(12)
        )
    }

    private val priorityCssProperties = listOf(
        "color", "cursor", "content", "clear", "clip-path", "columns", "column-gap",
        "background", "background-color", "background-image", "background-size", "background-position",
        "border", "border-radius", "border-color", "box-shadow", "box-sizing",
        "display", "position", "flex", "flex-direction", "flex-wrap", "justify-content", "align-items", "gap",
        "font-size", "font-weight", "font-family", "font-style", "line-height",
        "width", "height", "max-width", "min-width", "max-height", "min-height",
        "margin", "margin-top", "margin-bottom", "margin-left", "margin-right",
        "padding", "padding-top", "padding-bottom", "padding-left", "padding-right",
        "text-align", "text-decoration", "text-transform", "overflow", "opacity", "z-index",
        "transform", "transition", "animation", "top", "right", "bottom", "left"
    ).withIndex().associate { it.value to it.index }

    private fun computeCssSuggestions(text: String, cursor: Int, cssStartOffset: Int): CompletionState {
        val safeStart = cssStartOffset.coerceIn(0, cursor)
        var braceDepth = 0
        var inSingleQuote = false
        var inDoubleQuote = false
        var inComment = false
        var declStart = safeStart

        var i = safeStart
        while (i < cursor) {
            val ch = text[i]
            val next = if (i + 1 < cursor) text[i + 1] else '\u0000'
            when {
                inComment -> {
                    if (ch == '*' && next == '/') {
                        inComment = false
                        i++
                    }
                }
                inSingleQuote -> {
                    if (ch == '\\') i++ else if (ch == '\'') inSingleQuote = false
                }
                inDoubleQuote -> {
                    if (ch == '\\') i++ else if (ch == '"') inDoubleQuote = false
                }
                else -> {
                    when {
                        ch == '/' && next == '*' -> {
                            inComment = true
                            i++
                        }
                        ch == '\'' -> inSingleQuote = true
                        ch == '"' -> inDoubleQuote = true
                        ch == '{' -> {
                            braceDepth++
                            declStart = i + 1
                        }
                        ch == '}' -> {
                            if (braceDepth > 0) braceDepth--
                            declStart = i + 1
                        }
                        ch == ';' || ch == '\n' -> {
                            declStart = i + 1
                        }
                    }
                }
            }
            i++
        }

        if (inComment) return CompletionState()

        val currentDecl = text.substring(declStart, cursor)

        // VALUE mode: inside a rule block and after ':'
        if (braceDepth > 0 && currentDecl.contains(':')) {
            val colonRel = currentDecl.indexOf(':')
            val propName = currentDecl.substring(0, colonRel).trim().lowercase()
            if (propName.isEmpty() || !propName.all { it.isLetterOrDigit() || it == '-' }) {
                return CompletionState()
            }
            val colonAbs = declStart + colonRel
            val afterColon = text.substring(colonAbs + 1, cursor)

            // Token start is right after whitespace, comma, or '(' so multi-value properties work too
            var valStart = cursor
            while (valStart > colonAbs + 1) {
                val ch = text[valStart - 1]
                if (ch.isWhitespace() || ch == ',' || ch == '(') break
                valStart--
            }
            val valuePrefix = text.substring(valStart, cursor)
            val valueLower = valuePrefix.lowercase()
            val needsLeadingSpace = afterColon.isEmpty()

            val rawValues = CssAutocompleteData.propertyValues[propName]
                ?: CssAutocompleteData.fallbackValues

            val mapped = rawValues.map { raw ->
                val display = raw.replace("|", "")
                val insertBase = if (raw.contains('|')) raw else "$raw|"
                val finalInsert = if (needsLeadingSpace) " $insertBase" else insertBase
                Triple(display, finalInsert, raw)
            }

            val filtered = if (valueLower.isEmpty()) {
                mapped
            } else {
                val exact = mapped.filter { it.first.lowercase() == valueLower }
                val prefixMatch = mapped.filter {
                    val d = it.first.lowercase()
                    d.startsWith(valueLower) && d != valueLower
                }
                exact + prefixMatch
            }

            if (filtered.isEmpty()) return CompletionState()
            return CompletionState(
                tokenStart = valStart,
                tokenEnd = cursor,
                prefix = valuePrefix,
                suggestions = filtered.map { (display, insertText, _) ->
                    CompletionItem(
                        trigger = display,
                        label = display,
                        detail = "$propName value",
                        insertText = insertText,
                        kind = CompletionKind.VALUE
                    )
                }
            )
        }

        // PROPERTY mode: inside a rule block and before ':'
        if (braceDepth > 0) {
            var propStart = cursor
            while (propStart > declStart) {
                val ch = text[propStart - 1]
                if (ch.isLetterOrDigit() || ch == '-') propStart-- else break
            }
            val propPrefix = text.substring(propStart, cursor)
            if (propPrefix.isEmpty()) return CompletionState()
            val lower = propPrefix.lowercase()

            // Avoid duplicating ':' if the user already has a colon right after the cursor on this line
            var look = cursor
            while (look < text.length && (text[look] == ' ' || text[look] == '\t')) look++
            val colonAlreadyFollows = look < text.length && text[look] == ':'

            val exact = CssAutocompleteData.allProperties.filter { it == lower }
            val prefixMatches = CssAutocompleteData.allProperties
                .filter { it.startsWith(lower) && it != lower }
                .sortedWith(compareBy<String> { priorityCssProperties[it] ?: Int.MAX_VALUE }.thenBy { it })

            val matches = exact + prefixMatches
            if (matches.isEmpty()) return CompletionState()

            return CompletionState(
                tokenStart = propStart,
                tokenEnd = cursor,
                prefix = propPrefix,
                suggestions = matches.map { prop ->
                    CompletionItem(
                        trigger = prop,
                        label = prop,
                        detail = "CSS property",
                        insertText = if (colonAlreadyFollows) "$prop|" else "$prop: |;",
                        kind = CompletionKind.PROPERTY
                    )
                }
            )
        }

        // PSEUDO-CLASS mode: outside a rule block after ':' (e.g., a:hover)
        val lastColonInDecl = currentDecl.lastIndexOf(':')
        if (braceDepth == 0 && lastColonInDecl >= 0) {
            val pseudoStart = declStart + lastColonInDecl + 1
            val pseudoPrefix = text.substring(pseudoStart, cursor)
            if (pseudoPrefix.any { it.isWhitespace() || it == '{' || it == ',' }) {
                return CompletionState()
            }
            val lower = pseudoPrefix.lowercase()
            val matches = if (lower.isEmpty()) {
                CssAutocompleteData.pseudoClasses
            } else {
                CssAutocompleteData.pseudoClasses.filter {
                    it.replace("|", "").lowercase().startsWith(lower)
                }
            }
            if (matches.isEmpty()) return CompletionState()
            return CompletionState(
                tokenStart = pseudoStart,
                tokenEnd = cursor,
                prefix = pseudoPrefix,
                suggestions = matches.map { raw ->
                    val display = raw.replace("|", "")
                    CompletionItem(
                        trigger = ":$display",
                        label = ":$display",
                        detail = "CSS pseudo-class",
                        insertText = if (raw.contains('|')) raw else "$raw|",
                        kind = CompletionKind.KEYWORD
                    )
                }
            )
        }

        return CompletionState()
    }

    private fun detectEffectiveLanguage(text: String, cursor: Int, language: CodeLanguage): CodeLanguage {
        if (language != CodeLanguage.HTML) return language
        val before = text.substring(0, cursor.coerceIn(0, text.length))
        val lastStyleOpen = before.lastIndexOf("<style", ignoreCase = true)
        val lastStyleClose = before.lastIndexOf("</style", ignoreCase = true)
        if (lastStyleOpen > lastStyleClose && before.indexOf('>', startIndex = lastStyleOpen) in 0 until cursor) {
            return CodeLanguage.CSS
        }
        val lastScriptOpen = before.lastIndexOf("<script", ignoreCase = true)
        val lastScriptClose = before.lastIndexOf("</script", ignoreCase = true)
        if (lastScriptOpen > lastScriptClose && before.indexOf('>', startIndex = lastScriptOpen) in 0 until cursor) {
            return CodeLanguage.JAVASCRIPT
        }
        return language
    }

    fun applyCompletion(value: TextFieldValue, state: CompletionState, item: CompletionItem): TextFieldValue {
        val text = value.text
        var s = state.tokenStart.coerceIn(0, text.length)
        var e = state.tokenEnd.coerceIn(s, text.length)
        val rawInsert = item.insertText

        // If user typed inside auto-closed <h|>, replace the surrounding < and > cleanly
        if (rawInsert.startsWith("<") && s > 0 && text[s - 1] == '<') {
            s -= 1
            if (e < text.length && text[e] == '>') {
                e += 1
            }
        }

        val markerIdx = rawInsert.indexOf('|')
        val cleanInsert = if (markerIdx >= 0) rawInsert.removeRange(markerIdx, markerIdx + 1) else rawInsert

        // Preserve current line indentation for multi-line snippets
        val lineStart = text.lastIndexOf('\n', (s - 1).coerceAtLeast(0)).let { if (s == 0 || it < 0) 0 else it + 1 }
        val lineIndent = text.substring(lineStart, s).takeWhile { it == ' ' || it == '\t' }
        val indentedInsert = if (lineIndent.isNotEmpty() && cleanInsert.contains('\n')) {
            cleanInsert.replace("\n", "\n$lineIndent")
        } else {
            cleanInsert
        }
        val markerOffset = if (markerIdx >= 0) {
            val beforeMarker = rawInsert.substring(0, markerIdx)
            val extraIndent = beforeMarker.count { it == '\n' } * lineIndent.length
            markerIdx + extraIndent
        } else {
            indentedInsert.length
        }

        val updated = text.replaceRange(s, e, indentedInsert)
        val newCursor = (s + markerOffset).coerceIn(0, updated.length)
        return TextFieldValue(updated, TextRange(newCursor))
    }
}
