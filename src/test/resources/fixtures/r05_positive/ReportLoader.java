package sample.legacy;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;

public class ReportLoader {

  private String fetch(Path path) throws Exception {
    Connection conn = DriverManager.getConnection("jdbc:h2:mem:test");
    conn.close();
    return Files.readString(path);
  }
}
