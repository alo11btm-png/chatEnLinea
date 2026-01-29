package DB;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;

public class ContactsDao {
  public static class ContactInfo {
    public long userId;
    public String username;
    public String displayName;
    public boolean isOnline;
  }

  public void addContact(long userId, long contactId) throws Exception {
    String sql = "INSERT IGNORE INTO contacts(user_id, contact_id) VALUES (?,?)";
    try (Connection c = Db.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
      ps.setLong(1, userId);
      ps.setLong(2, contactId);
      ps.executeUpdate();
    }
  }

  public void removeContact(long userId, long contactId) throws Exception {
    String sql = "DELETE FROM contacts WHERE user_id = ? AND contact_id = ?";
    try (Connection c = Db.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
      ps.setLong(1, userId);
      ps.setLong(2, contactId);
      ps.executeUpdate();
    }
  }

  public List<ContactInfo> listContacts(long userId) throws Exception {
    String sql = "SELECT u.id, u.username, u.display_name FROM contacts c " +
                 "JOIN users u ON c.contact_id = u.id WHERE c.user_id = ? ORDER BY u.username";
    List<ContactInfo> list = new ArrayList<>();
    try (Connection c = Db.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
      ps.setLong(1, userId);
      try (ResultSet rs = ps.executeQuery()) {
        while (rs.next()) {
          ContactInfo ci = new ContactInfo();
          ci.userId = rs.getLong("id");
          ci.username = rs.getString("username");
          ci.displayName = rs.getString("display_name");
          ci.isOnline = false; // se actualiza desde el servidor
          list.add(ci);
        }
      }
    }
    return list;
  }
}
