# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Development Principles

### Think Before Coding

Don't assume. Don't hide confusion. Surface tradeoffs.

Before implementing:

- State your assumptions explicitly. If uncertain, ask.
- If multiple interpretations exist, present them - don't pick silently.
- If a simpler approach exists, say so. Push back when warranted.
- If something is unclear, stop. Name what's confusing. Ask.

### Simplicity First

Minimum code that solves the problem. Nothing speculative.

- No features beyond what was asked.
- No abstractions for single-use code.
- No "flexibility" or "configurability" that wasn't requested.
- No error handling for impossible scenarios.
- If you write 200 lines and it could be 50, rewrite it.
- Ask yourself: "Would a senior engineer say this is overcomplicated?" If yes, simplify.

## Code Style

- **Language:** All code, comments, and user-facing strings must be written in English
- Use descriptive variable and function names in English
- **Comments:** Only add comments that explain *why*, not *what*. Do not add comments that restate what the code obviously does. Comments are justified for non-obvious logic, workarounds, or business rules that aren't clear from the code alone.
- **Performance:** Always consider performance impact.

## Project Overview

This is a **Java library** that parses ZPL (Zebra Programming Language) and renders it to PNG images. It is a port of the Go library [zebrash](https://github.com/ingridhq/zebrash).

The original Go reference implementation lives upstream at [ingridhq/zebrash](https://github.com/ingridhq/zebrash) (ported from v1.38.0). When in doubt about parsing behaviour or rendering logic, compare against that Go code.

## Build & Run

```bash
# Build
./gradlew build

# Run tests
./gradlew test

# Build JAR only (no tests)
./gradlew jar
```

## Architecture

**Package structure:**

- `io.github.nikwenk.zpltoimage` — public API: `ZplToImage`, `RenderOptions`, `ZplParseException`, `ZplRenderException`
- `io.github.nikwenk.zpltoimage.parser` — ZPL tokenizer and parser (`ZplTokenizer`, `ZplParser`, `CommandParser`, `FieldResolver`, `FieldState`, `StoredFormat`, `VirtualPrinter`)
- `io.github.nikwenk.zpltoimage.model` — data model for parsed label elements (`LabelInfo`, `TextField`, `GraphicBox`, `GraphicCircle`, `GraphicDiagonalLine`, `GraphicField`, `Barcode*`, `FontInfo`, `FieldBlock`, `LabelPosition`, etc.)
- `io.github.nikwenk.zpltoimage.draw` — rendering to PNG (`LabelDrawer`, `Fonts`)

**Rendering pipeline:**

1. `ZplParser.parse(zpl)` tokenizes and interprets ZPL commands → produces a `LabelInfo`
2. `LabelDrawer.draw(labelInfo, options)` renders the label to a `BufferedImage`
3. Caller writes the image as PNG

## Reference Implementation

What each ZPL command does and what its parameters mean is specified in Zebra's
[ZPL II Programming Guide](https://www.zebra.com/content/dam/zebra/manuals/printers/common/programming/zpl-zbi2-pm-en.pdf)
(17 MB PDF). That manual is the authority on intended behaviour; keep a local copy at
`docs/zpl-ii-programming-guide.pdf` (git-ignored) instead of re-downloading it.

The original Go source lives upstream at [ingridhq/zebrash](https://github.com/ingridhq/zebrash):

- `parser.go` — ZPL command parsing
- `drawer.go` — image rendering
- `drawers/` — per-element draw routines
- `elements/` — element model structs
- `internal/` — internal helpers

When the Java behaviour is unclear or a bug is suspected, check the equivalent logic in the Go source first.

**Deviating from zebrash is wanted when it fixes a real defect** — it is a working implementation
to compare against, not an authority to be reproduced bug-for-bug. Where it disagrees with the
manual or with real printer output, they win. Leave a comment at the deviation naming the upstream
behaviour, and expect the goldens in `src/test/resources/testdata/` to shift, since zebrash
rasterised them.

## Dependencies

- `com.google.zxing:core` + `com.google.zxing:javase` — barcode generation (Code128, QR, EAN13, DataMatrix, PDF417, Aztec, Code39, 2of5)
- `org.junit.jupiter:junit-jupiter` — tests

## Tests

Tests live in [src/test/java/io/github/nikwenk/zpltoimage/](src/test/java/io/github/nikwenk/zpltoimage/) (`ZplTestdataTest`, `BarcodeContentTest`, `ZplInternTestdataTest`). Run with `./gradlew test`.

Always use Context7 MCP when I need library/API documentation, code generation, setup or configuration steps without me having to explicitly ask.
