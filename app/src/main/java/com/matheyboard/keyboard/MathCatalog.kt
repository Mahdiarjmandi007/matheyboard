package com.matheyboard.keyboard

data class MathCategory(
    val tab: String,
    val symbols: List<String>,
    val columns: Int = 6,
    val isLatex: Boolean = false,
)

/**
 * A deliberately broad catalogue: the important operators, constants, set
 * theory, calculus, Greek letters, arrows, geometry, currencies and LaTeX
 * snippets. Symbols are inserted as plain Unicode text.
 */
object MathCatalog {

    val categories: List<MathCategory> = listOf(
        MathCategory(
            tab = "±",
            symbols = listOf(
                "+", "−", "×", "÷", "⋅", "±", "∓", "=", "≠", "≈", "≉", "≡", "≢", "≔",
                "<", ">", "≤", "≥", "≦", "≧", "≨", "≩", "≪", "≫", "⋚", "⋛", "≲", "≳",
                "≺", "≻", "≼", "≽", "~", "∼", "≅", "≐", "≒", "≓", "∝", "∞",
                "√", "∛", "∜", "!", "∘", "∗", "∣", "∤", "|", "‖",
                "(", ")", "[", "]", "{", "}", "⌊", "⌋", "⌈", "⌉", "⟨", "⟩",
                "%", "‰", "‱",
            ),
        ),
        MathCategory(
            tab = "x²",
            symbols = listOf(
                "⁰", "¹", "²", "³", "⁴", "⁵", "⁶", "⁷", "⁸", "⁹",
                "⁺", "⁻", "⁼", "⁽", "⁾",
                "ᵃ", "ᵇ", "ᶜ", "ᵈ", "ᵉ", "ᶠ", "ᵍ", "ʰ", "ⁱ", "ʲ", "ᵏ", "ˡ", "ᵐ",
                "ⁿ", "ᵒ", "ᵖ", "ʳ", "ˢ", "ᵗ", "ᵘ", "ᵛ", "ʷ", "ˣ", "ʸ", "ᶻ", "ᵀ",
                "₀", "₁", "₂", "₃", "₄", "₅", "₆", "₇", "₈", "₉",
                "₊", "₋", "₌", "₍", "₎",
                "ₐ", "ₑ", "ₕ", "ᵢ", "ⱼ", "ₖ", "ₗ", "ₘ", "ₙ", "ₒ", "ₚ", "ᵣ", "ₛ",
                "ₜ", "ᵤ", "ᵥ", "ₓ",
                "\u20D7", "\u0304", "\u0302", "\u0307", "\u0308", "\u0303",
                "^", "_", "√", "∛", "∜",
            ),
        ),
        MathCategory(
            tab = "½",
            symbols = listOf(
                "½", "⅓", "⅔", "¼", "¾", "⅕", "⅖", "⅗", "⅘", "⅙", "⅚",
                "⅐", "⅛", "⅜", "⅝", "⅞", "⅑", "⅒", "↉", "⁄", "/", "÷",
                "%", "‰", "‱",
                "1/2", "1/3", "2/3", "1/4", "3/4", "1/5", "1/8", "3/8",
                "5/8", "7/8", ".", ",", ":", "∶",
            ),
        ),
        MathCategory(
            tab = "π",
            symbols = listOf(
                "α", "β", "γ", "δ", "ε", "ζ", "η", "θ", "ι", "κ", "λ", "μ",
                "ν", "ξ", "ο", "π", "ρ", "ς", "σ", "τ", "υ", "φ", "χ", "ψ",
                "ω", "Α", "Β", "Γ", "Δ", "Ε", "Ζ", "Η", "Θ", "Ι", "Κ", "Λ",
                "Μ", "Ν", "Ξ", "Ο", "Π", "Ρ", "Σ", "Τ", "Υ", "Φ", "Χ", "Ψ",
                "Ω", "ϑ", "ϖ", "ϱ", "ϕ", "ϐ", "ϵ", "ϴ", "ϰ",
            ),
        ),
        MathCategory(
            tab = "∫",
            symbols = listOf(
                "∑", "∏", "∐", "∫", "∬", "∭", "⨌", "∮", "∯", "∰", "∱", "∲",
                "∳", "∂", "∇", "∞", "→", "←", "↔", "⇄", "↑", "↓", "↕", "↦",
                "′", "″", "‴", "∕", "∖", "⋅", "∘", "⊗", "∗", "⋯", "⋮", "⋱",
                "≈", "≃", "≅", "≠", "≡", "≜", "†", "ᵀ",
                "lim", "d/dx", "dy/dx", "∂/∂x", "d", "dx", "dy", "dz", "dt",
                "Δ", "δ", "ε", "ℏ", "ℓ",
                "sin", "cos", "tan", "cot", "log", "ln", "exp", "det",
                "max", "min", "sup", "inf", "mod",
            ),
        ),
        MathCategory(
            tab = "∈",
            symbols = listOf(
                "∈", "∉", "∋", "∌", "∅", "∖", "∪", "∩", "⋃", "⋂",
                "⊂", "⊃", "⊆", "⊇", "⊄", "⊅", "⊈", "⊉", "⊊", "⊋", "⊏", "⊐", "⊑", "⊒",
                "∧", "∨", "¬", "⊻", "⊼", "⊽", "⇒", "⇔", "→", "↔", "≡", "≢", "≔",
                "⊕", "⊖", "⊗", "⊘", "⊙", "⊚", "⊛", "⊝", "×",
                "∀", "∃", "∄", "∴", "∵", "⊢", "⊬", "⊨", "⊭", "⊣", "⊥", "⟂", "⊤", "∎",
                "℘", "ℕ", "ℤ", "ℚ", "ℝ", "ℂ", "ℍ", "ℙ", "ℵ", "ℶ", "ℷ", "ℸ",
            ),
        ),
        MathCategory(
            tab = "→",
            symbols = listOf(
                "←", "→", "↑", "↓", "↔", "↕", "⇐", "⇒", "⇑", "⇓", "⇔", "⇕",
                "↖", "↗", "↘", "↙", "↚", "↛", "↮", "⟵", "⟶", "⟷", "⟸", "⟹",
                "⟺", "⟻", "⟼", "⟽", "⟾", "⟿", "↤", "↦", "↪", "↩", "↬", "⇝",
                "↠", "↣", "⇀", "⇁", "↼", "↽",
                "⇠", "⇢", "⇡", "⇣", "⇄", "⇅", "⇆", "⇇", "⇈", "⇉", "⇊", "⇋",
                "⇌", "⇍", "⇎", "⇏", "⇖", "⇗", "⇘", "⇙", "⇚", "⇛", "⇜", "⇞",
                "⇟",
            ),
        ),
        MathCategory(
            tab = "∠",
            symbols = listOf(
                "∠", "∡", "∢", "∟", "⊾", "⊿", "△", "▲", "▽", "▼", "□", "■",
                "▭", "▬", "▱", "○", "●", "◯", "◇", "◆", "◈", "◉", "◎", "⊙", "⊚",
                "⊥", "∥", "∦", "≅", "∼", "≃", "≡", "°", "′", "″", "‴", "⌒",
                "⊓", "⊔", "∎", "⌀",
            ),
        ),
        MathCategory(
            tab = "¥",
            symbols = listOf(
                "﷼", "\$", "€", "£", "¥", "₹", "₽", "₩", "₪", "₫", "₴", "₦", "₱", "₡",
                "₿", "¢", "¤", "₵", "₲", "₭", "₮", "₸", "₺", "₼", "₾",
                "₯", "₠", "₤", "₧", "₨",
            ),
        ),
        MathCategory(
            tab = "∗",
            symbols = listOf(
                "ℏ", "ℓ", "ℯ", "℮", "ℵ", "℃", "℉", "Å", "№",
                "✓", "✗", "☑", "☒", "★", "☆",
                "✦", "✧", "♠", "♣", "♥", "♦", "℗", "©", "®", "™", "§", "¶",
                "†", "‡", "•", "‣", "⁃", "⌘", "⌥", "⌃", "⇧", "⌫",
                "⌦", "⎋", "⏎", "⇥", "⋅", "⋯", "…",
            ),
        ),
        MathCategory(
            tab = "TeX",
            columns = 2,
            isLatex = true,
            symbols = listOf(
                "\\frac{}{}",
                "\\binom{}{}",
                "\\sqrt{}",
                "\\sqrt[n]{}",
                "\\int_{}^{}",
                "\\iint_{}^{}",
                "\\oint_{}",
                "\\sum_{}^{}",
                "\\prod_{}^{}",
                "\\lim_{x \\to }",
                "\\partial",
                "\\nabla",
                "\\infty",
                "\\pm",
                "\\mp",
                "\\times",
                "\\div",
                "\\cdot",
                "\\leq",
                "\\geq",
                "\\neq",
                "\\approx",
                "\\equiv",
                "\\propto",
                "\\in",
                "\\notin",
                "\\subset",
                "\\subseteq",
                "\\cup",
                "\\cap",
                "\\emptyset",
                "\\setminus",
                "\\forall",
                "\\exists",
                "\\land",
                "\\lor",
                "\\neg",
                "\\to",
                "\\mapsto",
                "\\Rightarrow",
                "\\Leftrightarrow",
                "x^{}",
                "x_{}",
                "\\sin",
                "\\cos",
                "\\tan",
                "\\log",
                "\\ln",
                "\\alpha",
                "\\beta",
                "\\gamma",
                "\\delta",
                "\\varepsilon",
                "\\zeta",
                "\\eta",
                "\\theta",
                "\\lambda",
                "\\mu",
                "\\xi",
                "\\pi",
                "\\rho",
                "\\sigma",
                "\\tau",
                "\\phi",
                "\\varphi",
                "\\psi",
                "\\omega",
                "\\Gamma",
                "\\Delta",
                "\\Lambda",
                "\\Pi",
                "\\Sigma",
                "\\Phi",
                "\\Psi",
                "\\Omega",
                "\\vec{}",
                "\\hat{}",
                "\\bar{}",
                "\\overline{}",
                "\\mathbf{}",
                "\\mathcal{}",
                "\\text{}",
                "\\left(  \\right)",
                "\\lfloor  \\rfloor",
                "\\lceil  \\rceil",
                "\\langle  \\rangle",
                "\\begin{pmatrix}  \\end{pmatrix}",
                "\\begin{bmatrix}  \\end{bmatrix}",
                "\\begin{cases}  \\end{cases}",
                "\\begin{}",
                "\\end{}",
                "\\dots",
                "\\cdots",
                "\\angle",
                "\\perp",
                "\\parallel",
                "\\triangle",
                "\\cong",
                "\\sim",
                "\\mathbb{R}",
                "\\mathbb{C}",
                "\\mathbb{N}",
                "\\mathbb{Z}",
                "\\mathbb{Q}",
            ),
        ),
    )

    /**
     * Number of cursor steps to move left after inserting a LaTeX template so
     * typing continues inside the first placeholder (e.g. `\frac{}{}` -> 3,
     * `\sqrt{}` -> 1, `\begin{cases}  \end{cases}` -> 12).
     */
    internal fun latexCursorLeftOffset(snippet: String): Int {
        val emptyBraces = snippet.indexOf("{}")
        if (emptyBraces >= 0) return snippet.length - (emptyBraces + 1)
        val doubleSpace = snippet.indexOf("  ")
        if (doubleSpace >= 0) return snippet.length - (doubleSpace + 1)
        val spaceBeforeBrace = snippet.indexOf(" }")
        if (spaceBeforeBrace >= 0) return snippet.length - (spaceBeforeBrace + 1)
        return 0
    }
}
