package sample.legacy;

import java.util.function.Function;

public class ReportLoaderWithFake {

  private String fetch(String key, Function<String, String> reader) {
    return reader.apply(key);
  }
}
