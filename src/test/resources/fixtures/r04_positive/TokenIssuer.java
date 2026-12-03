package sample.legacy;

import java.time.Instant;
import java.util.Date;
import java.util.Random;

public class TokenIssuer {

  private String nextToken() {
    Instant now = Instant.now();
    Date legacyDate = new Date();
    Random rng = new Random();
    return now.toString() + legacyDate.getTime() + rng.nextInt();
  }
}
