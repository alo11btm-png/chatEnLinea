package DB;

import java.sql.Connection;
import java.sql.PreparedStatement;

public class EventsDao {
  public void log(String type, String detail) {
    try {
      String sql = "INSERT INTO server_events(type, detail) VALUES (?,?)";
      try (Connection c = Db.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
        ps.setString(1, type);
        ps.setString(2, detail);
        ps.executeUpdate();
      }
    } catch (Exception e) {
      // No fallar si el log falla
      System.err.println("Error al registrar evento: " + e.getMessage());
    }
  }
}
