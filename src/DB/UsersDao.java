package DB;

import Seguridad.PasswordHash;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;

public class UsersDao {
  // Valores recomendados para PBKDF2
  public static final int DEFAULT_ITERATIONS = 120_000;

  public static class UserRow {
    public long id;
    public String username;
    public String displayName;
  }

  public UserRow findByUsername(String username) throws Exception {
    String sql = "SELECT id, username, display_name FROM users WHERE username = ?";
    try (Connection c = Db.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
      ps.setString(1, username);
      try (ResultSet rs = ps.executeQuery()) {
        if (!rs.next()) return null;
        UserRow u = new UserRow();
        u.id = rs.getLong("id");
        u.username = rs.getString("username");
        u.displayName = rs.getString("display_name");
        return u;
      }
    }
  }

  public long register(String username, char[] password, String displayName) throws Exception {
    byte[] salt = PasswordHash.newSalt();
    int it = DEFAULT_ITERATIONS;
    byte[] hash = PasswordHash.pbkdf2(password, salt, it);

    String sql = "INSERT INTO users(username, display_name, password_hash, password_salt, password_iterations) VALUES (?,?,?,?,?)";
    try (Connection c = Db.getConnection(); PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
      ps.setString(1, username);
      ps.setString(2, displayName);
      ps.setBytes(3, hash);
      ps.setBytes(4, salt);
      ps.setInt(5, it);
      ps.executeUpdate();
      try (ResultSet keys = ps.getGeneratedKeys()) {
        if (keys.next()) return keys.getLong(1);
      }
    }
    throw new IllegalStateException("No se pudo obtener el id del usuario.");
  }

  public UserRow findById(long id) throws Exception {
    String sql = "SELECT id, username, display_name FROM users WHERE id = ?";
    try (Connection c = Db.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
      ps.setLong(1, id);
      try (ResultSet rs = ps.executeQuery()) {
        if (!rs.next()) return null;
        UserRow u = new UserRow();
        u.id = rs.getLong("id");
        u.username = rs.getString("username");
        u.displayName = rs.getString("display_name");
        return u;
      }
    }
  }

  public boolean verifyLogin(String username, char[] password) throws Exception {
    String sql = "SELECT password_hash, password_salt, password_iterations FROM users WHERE username = ?";
    try (Connection c = Db.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
      ps.setString(1, username);
      try (ResultSet rs = ps.executeQuery()) {
        if (!rs.next()) return false;
        byte[] hash = rs.getBytes("password_hash");
        byte[] salt = rs.getBytes("password_salt");
        int it = rs.getInt("password_iterations");
        return PasswordHash.verify(password, salt, it, hash);
      }
    }
  }
}

