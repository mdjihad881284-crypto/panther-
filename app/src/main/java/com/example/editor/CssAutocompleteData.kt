package com.example.editor

/**
 * Comprehensive CSS property catalog and property-to-value mapping used by
 * AutocompleteEngine for context-aware property vs. value suggestions.
 */
object CssAutocompleteData {

    // Sorted alphabetically so prefix matches are clean and predictable.
    val allProperties: List<String> = listOf(
        "accent-color", "align-content", "align-items", "align-self", "all",
        "animation", "animation-delay", "animation-direction", "animation-duration",
        "animation-fill-mode", "animation-iteration-count", "animation-name",
        "animation-play-state", "animation-timing-function", "appearance", "aspect-ratio",
        "backdrop-filter", "backface-visibility", "background", "background-attachment",
        "background-blend-mode", "background-clip", "background-color", "background-image",
        "background-origin", "background-position", "background-repeat", "background-size",
        "border", "border-bottom", "border-bottom-color", "border-bottom-left-radius",
        "border-bottom-right-radius", "border-bottom-style", "border-bottom-width",
        "border-collapse", "border-color", "border-left", "border-left-color",
        "border-left-style", "border-left-width", "border-radius", "border-right",
        "border-right-color", "border-right-style", "border-right-width", "border-spacing",
        "border-style", "border-top", "border-top-color", "border-top-left-radius",
        "border-top-right-radius", "border-top-style", "border-top-width", "border-width",
        "bottom", "box-shadow", "box-sizing",
        "caret-color", "clear", "clip-path", "color", "color-scheme", "column-count",
        "column-gap", "column-rule", "columns", "contain", "content", "cursor",
        "direction", "display",
        "empty-cells",
        "filter", "flex", "flex-basis", "flex-direction", "flex-flow", "flex-grow",
        "flex-shrink", "flex-wrap", "float", "font", "font-family", "font-feature-settings",
        "font-size", "font-style", "font-variant", "font-variant-numeric", "font-weight",
        "gap", "grid", "grid-area", "grid-auto-columns", "grid-auto-flow", "grid-auto-rows",
        "grid-column", "grid-column-end", "grid-column-start", "grid-row", "grid-row-end",
        "grid-row-start", "grid-template", "grid-template-areas", "grid-template-columns",
        "grid-template-rows",
        "height", "hyphens",
        "inset", "isolation",
        "justify-content", "justify-items", "justify-self",
        "left", "letter-spacing", "line-height", "list-style", "list-style-position",
        "list-style-type",
        "margin", "margin-bottom", "margin-left", "margin-right", "margin-top",
        "max-height", "max-width", "min-height", "min-width", "mix-blend-mode",
        "object-fit", "object-position", "opacity", "order", "outline", "outline-color",
        "outline-offset", "outline-style", "outline-width", "overflow", "overflow-wrap",
        "overflow-x", "overflow-y",
        "padding", "padding-bottom", "padding-left", "padding-right", "padding-top",
        "perspective", "place-content", "place-items", "place-self", "pointer-events",
        "position",
        "quotes",
        "resize", "right", "rotate", "row-gap",
        "scale", "scroll-behavior", "scroll-snap-align", "scroll-snap-type",
        "tab-size", "table-layout", "text-align", "text-decoration", "text-decoration-color",
        "text-decoration-line", "text-decoration-style", "text-indent", "text-overflow",
        "text-shadow", "text-transform", "top", "touch-action", "transform",
        "transform-origin", "transition", "transition-delay", "transition-duration",
        "transition-property", "transition-timing-function", "translate",
        "user-select",
        "vertical-align", "visibility",
        "white-space", "width", "will-change", "word-break", "word-spacing",
        "z-index"
    )

    private val colorValues = listOf(
        "red", "blue", "green", "black", "white", "yellow", "orange", "purple",
        "pink", "cyan", "gray", "transparent", "currentColor", "inherit",
        "rgb(|)", "rgba(|)", "hsl(|)", "#|", "var(|)"
    )

    private val dimensionValues = listOf(
        "auto", "0", "100%", "50%", "100vh", "100vw", "fit-content",
        "max-content", "min-content", "calc(|)", "var(|)", "inherit"
    )

    private val alignmentMainValues = listOf(
        "center", "space-between", "space-around", "space-evenly",
        "flex-start", "flex-end", "start", "end", "stretch"
    )

    private val alignmentCrossValues = listOf(
        "center", "flex-start", "flex-end", "stretch", "baseline", "start", "end"
    )

    private val borderStyleValues = listOf(
        "solid", "dashed", "dotted", "double", "none", "groove", "ridge", "inset", "outset"
    )

    val propertyValues: Map<String, List<String>> = mapOf(
        // Colors
        "color" to colorValues,
        "background-color" to colorValues,
        "border-color" to colorValues,
        "border-top-color" to colorValues,
        "border-right-color" to colorValues,
        "border-bottom-color" to colorValues,
        "border-left-color" to colorValues,
        "outline-color" to colorValues,
        "text-decoration-color" to colorValues,
        "caret-color" to colorValues,
        "accent-color" to colorValues,
        "background" to (colorValues + listOf("none", "linear-gradient(|)", "radial-gradient(|)", "url(\"|\")", "center", "cover", "no-repeat")),
        "background-image" to listOf("none", "url(\"|\")", "linear-gradient(|)", "radial-gradient(|)"),
        "background-size" to listOf("cover", "contain", "auto", "100% 100%"),
        "background-repeat" to listOf("no-repeat", "repeat", "repeat-x", "repeat-y", "round", "space"),
        "background-position" to listOf("center", "top", "bottom", "left", "right", "top left", "top right", "bottom left", "bottom right"),

        // Layout
        "display" to listOf("flex", "grid", "block", "inline-block", "inline", "inline-flex", "inline-grid", "none", "contents", "table", "flow-root"),
        "position" to listOf("relative", "absolute", "fixed", "sticky", "static"),
        "float" to listOf("left", "right", "none"),
        "clear" to listOf("both", "left", "right", "none"),
        "box-sizing" to listOf("border-box", "content-box"),
        "overflow" to listOf("hidden", "auto", "scroll", "visible", "clip"),
        "overflow-x" to listOf("hidden", "auto", "scroll", "visible", "clip"),
        "overflow-y" to listOf("hidden", "auto", "scroll", "visible", "clip"),
        "visibility" to listOf("visible", "hidden", "collapse"),
        "object-fit" to listOf("cover", "contain", "fill", "scale-down", "none"),

        // Flexbox & Grid
        "flex-direction" to listOf("row", "column", "row-reverse", "column-reverse"),
        "flex-wrap" to listOf("wrap", "nowrap", "wrap-reverse"),
        "justify-content" to alignmentMainValues,
        "align-content" to alignmentMainValues,
        "place-content" to alignmentMainValues,
        "align-items" to alignmentCrossValues,
        "align-self" to alignmentCrossValues,
        "justify-items" to alignmentCrossValues,
        "justify-self" to alignmentCrossValues,
        "place-items" to alignmentCrossValues,
        "place-self" to alignmentCrossValues,
        "grid-auto-flow" to listOf("row", "column", "dense", "row dense", "column dense"),
        "grid-template-columns" to listOf("repeat(|3, 1fr)", "1fr 1fr", "auto 1fr", "minmax(|200px, 1fr)", "none"),

        // Typography
        "text-align" to listOf("center", "left", "right", "justify", "start", "end"),
        "text-decoration" to listOf("none", "underline", "line-through", "overline"),
        "text-decoration-line" to listOf("none", "underline", "line-through", "overline"),
        "text-decoration-style" to listOf("solid", "double", "dotted", "dashed", "wavy"),
        "text-transform" to listOf("uppercase", "lowercase", "capitalize", "none"),
        "text-overflow" to listOf("ellipsis", "clip"),
        "font-weight" to listOf("100", "200", "300", "400", "500", "600", "700", "800", "900", "normal", "bold", "bolder", "lighter"),
        "font-style" to listOf("normal", "italic", "oblique"),
        "font-family" to listOf("sans-serif", "serif", "monospace", "system-ui", "cursive", "inherit"),
        "white-space" to listOf("nowrap", "pre", "pre-wrap", "pre-line", "normal"),
        "word-break" to listOf("break-word", "break-all", "keep-all", "normal"),
        "overflow-wrap" to listOf("break-word", "anywhere", "normal"),
        "vertical-align" to listOf("middle", "top", "bottom", "baseline", "sub", "super"),
        "direction" to listOf("ltr", "rtl"),
        "list-style" to listOf("none", "disc", "circle", "square", "decimal"),
        "list-style-type" to listOf("none", "disc", "circle", "square", "decimal"),
        "list-style-position" to listOf("inside", "outside"),

        // Borders & effects
        "border-style" to borderStyleValues,
        "border-top-style" to borderStyleValues,
        "border-right-style" to borderStyleValues,
        "border-bottom-style" to borderStyleValues,
        "border-left-style" to borderStyleValues,
        "outline-style" to borderStyleValues,
        "border" to listOf("none", "1px solid |", "2px solid |", "1px dashed |", "1px dotted |"),
        "border-collapse" to listOf("collapse", "separate"),
        "box-shadow" to listOf("none", "0 4px 12px rgba(0,0,0,0.2)", "0 8px 24px rgba(0,0,0,0.3)", "inset 0 2px 4px rgba(0,0,0,0.2)"),
        "opacity" to listOf("0", "0.25", "0.5", "0.75", "0.9", "1"),
        "z-index" to listOf("0", "1", "10", "50", "100", "999", "9999", "auto"),

        // Interaction & Animation
        "cursor" to listOf("pointer", "default", "text", "not-allowed", "grab", "grabbing", "move", "crosshair", "wait", "help", "zoom-in", "zoom-out", "none"),
        "pointer-events" to listOf("none", "auto", "all"),
        "user-select" to listOf("none", "text", "all", "auto"),
        "resize" to listOf("none", "both", "horizontal", "vertical"),
        "scroll-behavior" to listOf("smooth", "auto"),
        "scroll-snap-type" to listOf("x mandatory", "y mandatory", "x proximity", "y proximity", "none"),
        "scroll-snap-align" to listOf("start", "center", "end", "none"),
        "animation-direction" to listOf("normal", "reverse", "alternate", "alternate-reverse"),
        "animation-fill-mode" to listOf("forwards", "backwards", "both", "none"),
        "animation-iteration-count" to listOf("infinite", "1", "2", "3"),
        "animation-timing-function" to listOf("ease", "ease-in", "ease-out", "ease-in-out", "linear"),
        "transition-timing-function" to listOf("ease", "ease-in", "ease-out", "ease-in-out", "linear"),
        "transition" to listOf("all 0.2s ease", "all 0.3s ease-in-out", "opacity 0.2s ease", "transform 0.2s ease", "none"),
        "transform" to listOf("none", "scale(|1.05)", "translate(|0, 0)", "translateY(|-2px)", "rotate(|45deg)"),

        // Dimensions & spacing
        "width" to dimensionValues,
        "height" to dimensionValues,
        "min-width" to dimensionValues,
        "max-width" to dimensionValues,
        "min-height" to dimensionValues,
        "max-height" to dimensionValues,
        "margin" to dimensionValues,
        "margin-top" to dimensionValues,
        "margin-right" to dimensionValues,
        "margin-bottom" to dimensionValues,
        "margin-left" to dimensionValues,
        "padding" to dimensionValues,
        "padding-top" to dimensionValues,
        "padding-right" to dimensionValues,
        "padding-bottom" to dimensionValues,
        "padding-left" to dimensionValues,
        "top" to dimensionValues,
        "right" to dimensionValues,
        "bottom" to dimensionValues,
        "left" to dimensionValues,
        "gap" to listOf("4px", "8px", "12px", "16px", "20px", "24px", "0", "1rem", "var(|)"),
        "border-radius" to listOf("4px", "8px", "12px", "16px", "24px", "50%", "9999px", "0", "var(|)"),
        "font-size" to listOf("12px", "14px", "16px", "18px", "20px", "24px", "32px", "0.875rem", "1rem", "1.25rem", "1.5rem", "clamp(|)"),
        "line-height" to listOf("1", "1.2", "1.4", "1.5", "1.6", "1.75", "normal"),
        "content" to listOf("\"\"", "\"|\"", "none", "normal", "attr(|)")
    )

    val fallbackValues: List<String> = listOf("inherit", "initial", "unset", "none", "auto", "var(|)")

    val pseudoClasses: List<String> = listOf(
        "hover", "focus", "focus-visible", "active", "visited", "disabled", "checked",
        "first-child", "last-child", "nth-child(|)", "not(|)", "before", "after",
        "placeholder", "root"
    )
}
