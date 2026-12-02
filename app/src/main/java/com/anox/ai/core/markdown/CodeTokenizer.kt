package com.anox.ai.core.markdown

/**
 * Lightweight, dependency-free code tokenizer for fenced code blocks
 * (DESIGN_SYSTEM §5 — code blocks get JetBrains Mono on a neutral surface;
 * comments/strings/keywords get subtle monochrome weight changes, never
 * colored syntax themes).
 *
 * Heuristic only: recognises line comments, block comments, strings,
 * numbers, keywords and function calls across common languages. Unknown
 * languages fall back to the generic keyword set.
 */
object CodeTokenizer {

    enum class TokenKind { PLAIN, KEYWORD, STRING, COMMENT, NUMBER, FUNCTION }

    data class Token(val text: String, val kind: TokenKind)

    private val GENERIC_KEYWORDS = setOf(
        "if", "else", "for", "while", "return", "break", "continue",
        "true", "false", "null", "None", "True", "False",
        "import", "from", "class", "def", "function", "const", "let", "var",
        "val", "fun", "object", "interface", "enum", "try", "catch", "finally",
        "throw", "new", "this", "super", "static", "public", "private",
        "protected", "internal", "override", "suspend", "when", "in", "is",
        "as", "package", "export", "default", "switch", "case", "do", "yield",
        "async", "await", "void", "int", "string", "bool", "boolean", "float",
        "double", "long", "char", "self", "lambda", "pass", "raise", "with",
        "assert", "global", "elif", "unless", "end", "then", "func", "struct",
        "impl", "pub", "mut", "use", "match", "loop", "fn",
    )

    private val C_LIKE_KEYWORDS = GENERIC_KEYWORDS + setOf(
        "sizeof", "typedef", "unsigned", "signed", "volatile", "constexpr",
        "namespace", "using", "template", "typename", "virtual", "delete",
        "goto", "asm", "auto", "register", "union", "goto",
    )

    fun tokenize(code: String, language: String?): List<List<Token>> {
        val keywords = when (language?.lowercase()) {
            "c", "c++", "cpp", "h", "hpp", "java", "kotlin", "kt", "swift",
            "csharp", "cs", "objective-c",
            -> C_LIKE_KEYWORDS
            else -> GENERIC_KEYWORDS
        }
        val lineComment = when (language?.lowercase()) {
            "python", "py", "ruby", "rb", "shell", "sh", "bash", "yaml", "yml",
            "toml", "r", "perl",
            -> "#"
            else -> "//"
        }

        val lines = code.split('\n')
        val result = mutableListOf<List<Token>>()
        var inBlockComment = false

        for (line in lines) {
            val tokens = mutableListOf<Token>()
            var i = 0
            val n = line.length

            while (i < n) {
                if (inBlockComment) {
                    val end = line.indexOf("*/", i)
                    if (end < 0) {
                        tokens += Token(line.substring(i), TokenKind.COMMENT)
                        i = n
                    } else {
                        tokens += Token(line.substring(i, end + 2), TokenKind.COMMENT)
                        inBlockComment = false
                        i = end + 2
                    }
                    continue
                }

                val rest = line.substring(i)

                // Line comment
                if (rest.startsWith(lineComment)) {
                    tokens += Token(rest, TokenKind.COMMENT)
                    break
                }
                // Block comment start
                if (rest.startsWith("/*")) {
                    val end = line.indexOf("*/", i + 2)
                    if (end < 0) {
                        tokens += Token(rest, TokenKind.COMMENT)
                        inBlockComment = true
                        i = n
                    } else {
                        tokens += Token(line.substring(i, end + 2), TokenKind.COMMENT)
                        i = end + 2
                    }
                    continue
                }

                val c = line[i]

                // Strings
                if (c == '"' || c == '\'' || c == '`') {
                    var j = i + 1
                    while (j < n && line[j] != c) {
                        if (line[j] == '\\') j++
                        j++
                    }
                    val end = if (j < n) j else n - 1
                    tokens += Token(line.substring(i, end + 1), TokenKind.STRING)
                    i = end + 1
                    continue
                }

                // Numbers
                if (c.isDigit()) {
                    var j = i
                    while (j < n && (line[j].isDigit() || line[j] == '.' || line[j] == '_' ||
                        line[j] == 'x' || line[j] == 'X' ||
                        (line[j].isLetterOrDigit() && line[j] in "abcdefABCDEF")
                    )
                    ) {
                        j++
                    }
                    tokens += Token(line.substring(i, j), TokenKind.NUMBER)
                    i = j
                    continue
                }

                // Identifiers / keywords / calls
                if (c.isLetter() || c == '_') {
                    var j = i
                    while (j < n && (line[j].isLetterOrDigit() || line[j] == '_')) j++
                    val word = line.substring(i, j)
                    val after = line.substring(j).trimStart()
                    val kind = when {
                        word in keywords -> TokenKind.KEYWORD
                        after.startsWith("(") -> TokenKind.FUNCTION
                        else -> TokenKind.PLAIN
                    }
                    tokens += Token(word, kind)
                    i = j
                    continue
                }

                // Whitespace / punctuation — glue into plain runs
                var j = i
                while (j < n && !line[j].isLetterOrDigit() && line[j] != '_' &&
                    line[j] != '"' && line[j] != '\'' && line[j] != '`'
                ) {
                    // stop if a line/block comment starts here
                    if (line.substring(j).startsWith(lineComment) ||
                        line.substring(j).startsWith("/*")
                    ) {
                        break
                    }
                    j++
                }
                if (j == i) j = i + 1
                tokens += Token(line.substring(i, j), TokenKind.PLAIN)
                i = j
            }

            result += if (tokens.isEmpty()) listOf(Token("", TokenKind.PLAIN)) else tokens
        }
        return result
    }
}
