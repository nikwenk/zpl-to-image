package io.github.nikwenk.zpltoimage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class RenderResultTest {

  private static final RenderOptions MONO = RenderOptions.builder().grayscaleOutput(false).build();

  @Test
  void singleLabelSourceReportsCountOne() throws Exception {
    byte[] zpl = ZplTestdataTest.loadResource("testdata/gb_normal.zpl");
    RenderResult result = ZplToImage.render(zpl, MONO);
    assertEquals(1, result.labelCount());
    assertTrue(result.png().length > 0);
  }

  @Test
  void multiLabelSourceReportsTotalCountForEveryIndex() throws Exception {
    byte[] zpl = ZplTestdataTest.loadResource("testdata/pnldpd.zpl");

    RenderResult first = ZplToImage.render(zpl, MONO);
    assertEquals(2, first.labelCount());

    // The count is the total, independent of which label was selected
    RenderResult second = ZplToImage.render(zpl,
        RenderOptions.builder().labelIndex(1).grayscaleOutput(false).build());
    assertEquals(2, second.labelCount());
  }
}
