package io.github.nikwenk.zpltoimage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class RenderOptionsTest {

    @Test
    void defaultsAre4x8InchesAt203Dpi() {
        RenderOptions opts = RenderOptions.defaults();
        assertEquals(101.6, opts.labelWidthMm());
        assertEquals(203.2, opts.labelHeightMm());
        assertEquals(8, opts.dpmm());
    }

    @Test
    void cmIsConvertedToMm() {
        RenderOptions opts = RenderOptions.builder().widthCm(10).heightCm(15).build();
        assertEquals(100.0, opts.labelWidthMm());
        assertEquals(150.0, opts.labelHeightMm());
    }

    @Test
    void inchesAreConvertedToMm() {
        RenderOptions opts = RenderOptions.builder().widthInches(4).heightInches(6).build();
        assertEquals(101.6, opts.labelWidthMm(), 1e-9);
        assertEquals(152.4, opts.labelHeightMm(), 1e-9);
    }

    @Test
    void dpiIsRoundedToNearestDpmm() {
        assertEquals(6, RenderOptions.builder().dpi(152).build().dpmm());
        assertEquals(8, RenderOptions.builder().dpi(203).build().dpmm());
        assertEquals(12, RenderOptions.builder().dpi(300).build().dpmm());
        assertEquals(24, RenderOptions.builder().dpi(600).build().dpmm());
    }

    @Test
    void lastUnitCallWins() {
        RenderOptions opts = RenderOptions.builder().widthMm(50).widthInches(4).build();
        assertEquals(101.6, opts.labelWidthMm(), 1e-9);
    }

    @Test
    void invalidValuesAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> RenderOptions.builder().dpi(0).build());
        assertThrows(IllegalArgumentException.class, () -> RenderOptions.builder().dpi(12).build());
        assertThrows(IllegalArgumentException.class, () -> RenderOptions.builder().widthCm(-1).build());
        assertThrows(IllegalArgumentException.class, () -> RenderOptions.builder().heightInches(0).build());
    }
}
