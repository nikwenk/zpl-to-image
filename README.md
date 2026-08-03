# zpl-to-image

[![CI](https://github.com/nikwenk/zpl-to-image/actions/workflows/ci.yml/badge.svg)](https://github.com/nikwenk/zpl-to-image/actions/workflows/ci.yml)

Java library that parses ZPL II (Zebra Programming Language) and renders it to PNG.
A port of the Go library [zebrash](https://github.com/ingridhq/zebrash).

> **Not actively maintained.** This is a personal project published as-is, with no
> guarantee of support, updates, or responses to issues and pull requests. Feel free
> to use or fork it under the terms of the [LICENSE](LICENSE).

## Build

```bash
./gradlew build      # build + test
./gradlew test       # tests only
./gradlew jar        # JAR to build/libs/
```

Requires **Java 21**. Runtime dependencies (both Apache-2.0):
`com.google.zxing:core` and `uk.org.okapibarcode:okapibarcode`.

## Getting the library

Not on Maven Central. Grab the JAR, sources, javadoc and POM from the
[latest release](https://github.com/nikwenk/zpl-to-image/releases/latest).

## Usage

```java
byte[] zpl = Files.readAllBytes(Path.of("label.zpl"));

RenderResult result = ZplToImage.render(zpl, RenderOptions.builder()
        .widthInches(4)
        .heightInches(6)
        .dpi(203)
        .build());

byte[] png = result.png();
int labels = result.labelCount(); // total labels in the ZPL source
int width = result.widthDots();   // rendered size, one pixel per printer dot
```

Dimensions can be given in millimetres (`widthMm`/`heightMm`), centimetres
(`widthCm`/`heightCm`) or inches (`widthInches`/`heightInches`); the resolution
as `dpmm` or `dpi` (rounded to whole dots per mm — 152/203/300/600 dpi map
exactly to 6/8/12/24 dpmm). `RenderOptions.defaults()` is 4 × 8 inch at 203 dpi
(101.6 × 203.2 mm at 8 dpmm).
Further options: `labelIndex` (with multiple `^XA…^XZ` blocks — pick any index
in `0..labelCount-1`), `enableInvertedLabels` (`^POI`), `grayscaleOutput` (on by
default; `false` yields pure black and white like a real printer).

`autoSize` ignores the configured dimensions and measures the output from what the
label actually draws — from the rendered pixels, not from `^PW`/`^LL`. Only the right and
bottom edges are trimmed, so fields keep their `^FO` coordinates; the far edge of the
content is rounded up to whole centimetres.

```java
RenderResult r = ZplToImage.render(zpl, RenderOptions.builder().autoSize(true).build());
double mm = r.widthMm(); // measured label width, e.g. 70.0
```

**Input is a `byte[]`, not a `String`.** ZPL is byte-oriented: `^CI` determines
which code page the `^FD` payload is read in. The `String` overload only works for
UTF-8 content (`^CI28`).

## Supported commands

```
^A  ^B0 ^B2 ^B3 ^B7 ^BC ^BD ^BE ^BO ^BQ ^BX ^BY ^CC ^CF ^CI ^CT ^CW ^DF ^FB ^FD
^FH ^FN ^FO ^FP ^FR ^FS ^FT ^FV ^FW ^GB ^GC ^GD ^GE ^GF ^GS ^IL ^LH ^LR ^PO ^PW
^XA ^XF ^XG ^XZ ~CC ~CT ~DG ~DU
```

Barcodes: Code 128 (modes N/A/D/U), Code 39, Interleaved 2 of 5, EAN-13, QR,
DataMatrix, PDF417, Aztec, Maxicode.

## Limitations

- **Pixel accuracy:** text rasterization is inherently not pixel-identical to other
  renderers; the golden tests therefore compare with a tolerance.

## Tests

`ZplTestdataTest` renders 62 labels and compares them pixel-by-pixel against
golden PNGs (differences are written as diffs to `build/test-diff/`).
`BarcodeContentTest` reads rendered barcodes back and verifies their content.
`ZplInternTestdataTest` renders internal labels to `build/test-actual-intern/`
for visual inspection (the labels themselves are not checked in).

## Example

A UPS label (test data) rendered to PNG:

<img src="src/test/resources/testdata/ups_grayscale.png" alt="Rendered UPS label" width="300">

