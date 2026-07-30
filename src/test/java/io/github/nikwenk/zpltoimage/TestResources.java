package io.github.nikwenk.zpltoimage;

import java.io.IOException;
import java.io.InputStream;

/** Loads test resources, shared by every test class that reads labels or goldens. */
final class TestResources {

  private TestResources() {
  }

  static byte[] load(String path) throws IOException {
    try (InputStream is = TestResources.class.getClassLoader().getResourceAsStream(path)) {
      if (is == null) {
        throw new IOException("Test resource not found: " + path);
      }
      return is.readAllBytes();
    }
  }
}
