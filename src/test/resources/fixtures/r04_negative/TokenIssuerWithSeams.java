package sample.legacy;

import java.time.Clock;
import java.time.Instant;

public class TokenIssuerWithSeams {

  private String nextToken(Clock clock) {
    Instant now = Instant.now(clock);
    return now.toString();
  }
}
