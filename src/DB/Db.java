package DB;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class Db {
  // Ajusta si quieres moverlo a un archivo de config
  public static final String URL = "jdbc:mysql://localhost:3306/ChatTcp?useSSL=false&serverTimezone=UTC&characterEncoding=utf8&allowPublicKeyRetrieval=true";
  public static final String USER = "root";
  public static final String PASS = "root";

  public static Connection getConnection() throws SQLException {
    return DriverManager.getConnection(URL, USER, PASS);
  }
}

