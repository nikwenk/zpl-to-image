package io.github.nikwenk.zpltoimage.draw;

import io.github.nikwenk.zpltoimage.model.BarcodeMaxicode;

import uk.org.okapibarcode.backend.MaxiCode;
import uk.org.okapibarcode.graphics.Color;
import uk.org.okapibarcode.output.Java2DRenderer;

import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;

/**
 * Draws ^BD Maxicode symbols via OkapiBarcode.
 *
 * <p>Unlike every other symbology a Maxicode has a <em>fixed physical size</em> (ISO 16023),
 * so it does not scale with the ^BY module width — the size follows from the print
 * resolution alone.
 *
 * <p>The scale constant was calibrated against the golden image of ups_surepost.zpl by
 * measuring the ink extent of both renderers and comparing like for
 * like; the result lands within two dots of the reference. It is expressed in millimetres
 * because the symbol is physically sized — but only one resolution (8 dpmm) was available
 * to calibrate against, so the scaling with dpmm follows from that property rather than
 * from a second measurement.
 */
final class MaxicodeRenderer {

    /** Physical size of one Okapi layout unit. Symbol measured 210 x 202 dots at 8 dpmm. */
    private static final double MM_PER_OKAPI_UNIT = 0.3564;

    private MaxicodeRenderer() {}

    static void draw(Graphics2D g, BarcodeMaxicode bc, int dpmm) {
        BarcodeMaxicode.Input input = bc.parseInput();
        if (input == null) return;

        MaxiCode symbol = new MaxiCode();
        symbol.setMode(bc.mode);
        // Only the postal modes carry a primary message; 4-6 encode everything as secondary
        if (bc.mode == 2 || bc.mode == 3) {
            symbol.setPrimary(input.primary());
        }

        try {
            symbol.setContent(input.secondary());
        } catch (Exception e) {
            return;   // unencodable payload: skip the symbol rather than fail the whole label
        }

        // No offset: Okapi's symbol box carries its own margin, which lines up with the
        // ^FO origin. Adding one on top shifts the symbol down and to the right.
        AffineTransform saved = g.getTransform();
        g.translate(bc.position.x, bc.position.y);
        new Java2DRenderer(g, MM_PER_OKAPI_UNIT * dpmm, Color.WHITE, Color.BLACK).render(symbol);
        g.setTransform(saved);
    }
}
