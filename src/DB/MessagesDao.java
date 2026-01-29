package DB;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class MessagesDao {
  public static class MessageRow {
    public String msgUid;
    public String kind;
    public long senderId;
    public String senderUsername;
    public Long recipientUserId;
    public Long groupId;
    public String ciphertext;
    public Timestamp createdAt;
  }

  public String storeMessage(String kind, long senderId, Long recipientUserId, Long groupId, String ciphertext) throws Exception {
    String uid = UUID.randomUUID().toString();
    String sql = "INSERT INTO messages(msg_uid, kind, sender_id, recipient_user_id, group_id, ciphertext) VALUES (?,?,?,?,?,?)";
    try (Connection c = Db.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
      ps.setString(1, uid);
      ps.setString(2, kind);
      ps.setLong(3, senderId);
      if (recipientUserId != null) ps.setLong(4, recipientUserId);
      else ps.setNull(4, java.sql.Types.BIGINT);
      if (groupId != null) ps.setLong(5, groupId);
      else ps.setNull(5, java.sql.Types.BIGINT);
      ps.setString(6, ciphertext);
      ps.executeUpdate();
    }
    return uid;
  }

  public void storeFile(long messageId, String filename, String mime, byte[] ciphertext) throws Exception {
    String sql = "INSERT INTO message_files(message_id, filename, mime, size_bytes, ciphertext) VALUES (?,?,?,?,?)";
    try (Connection c = Db.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
      ps.setLong(1, messageId);
      ps.setString(2, filename);
      ps.setString(3, mime);
      ps.setInt(4, ciphertext.length);
      ps.setBytes(5, ciphertext);
      ps.executeUpdate();
    }
  }

  public List<MessageRow> getUndeliveredMessages(long userId) throws Exception {
    String sql = "SELECT m.msg_uid, m.kind, m.sender_id, u.username as sender_username, " +
                 "m.recipient_user_id, m.group_id, m.ciphertext, m.created_at " +
                 "FROM messages m JOIN users u ON m.sender_id = u.id " +
                 "LEFT JOIN message_receipts r ON m.id = r.message_id AND r.user_id = ? " +
                 "WHERE (m.recipient_user_id = ? OR m.group_id IN (SELECT group_id FROM group_members WHERE user_id = ?)) " +
                 "AND r.delivered_at IS NULL ORDER BY m.created_at";
    List<MessageRow> list = new ArrayList<>();
    try (Connection c = Db.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
      ps.setLong(1, userId);
      ps.setLong(2, userId);
      ps.setLong(3, userId);
      try (ResultSet rs = ps.executeQuery()) {
        while (rs.next()) {
          MessageRow msg = new MessageRow();
          msg.msgUid = rs.getString("msg_uid");
          msg.kind = rs.getString("kind");
          msg.senderId = rs.getLong("sender_id");
          msg.senderUsername = rs.getString("sender_username");
          msg.recipientUserId = rs.getObject("recipient_user_id", Long.class);
          msg.groupId = rs.getObject("group_id", Long.class);
          msg.ciphertext = rs.getString("ciphertext");
          msg.createdAt = rs.getTimestamp("created_at");
          list.add(msg);
        }
      }
    }
    return list;
  }

  public void markDelivered(String msgUid, long userId) throws Exception {
    String sql = "INSERT INTO message_receipts(message_id, user_id, delivered_at) " +
                 "SELECT id, ?, NOW() FROM messages WHERE msg_uid = ? " +
                 "ON DUPLICATE KEY UPDATE delivered_at = NOW()";
    try (Connection c = Db.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
      ps.setLong(1, userId);
      ps.setString(2, msgUid);
      ps.executeUpdate();
    }
  }

  public void markRead(String msgUid, long userId) throws Exception {
    String sql = "UPDATE message_receipts SET read_at = NOW() " +
                 "WHERE message_id = (SELECT id FROM messages WHERE msg_uid = ?) AND user_id = ?";
    try (Connection c = Db.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
      ps.setString(1, msgUid);
      ps.setLong(2, userId);
      ps.executeUpdate();
    }
  }

  public List<MessageRow> getHistory(long userId, Long otherUserId, Long groupId, int limit) throws Exception {
    StringBuilder sql = new StringBuilder("SELECT m.msg_uid, m.kind, m.sender_id, u.username as sender_username, " +
                                           "m.recipient_user_id, m.group_id, m.ciphertext, m.created_at " +
                                           "FROM messages m JOIN users u ON m.sender_id = u.id WHERE ");
    if (otherUserId != null) {
      sql.append("((m.sender_id = ? AND m.recipient_user_id = ?) OR (m.sender_id = ? AND m.recipient_user_id = ?)) ");
    } else if (groupId != null) {
      sql.append("m.group_id = ? ");
    }
    sql.append("ORDER BY m.created_at DESC LIMIT ?");
    List<MessageRow> list = new ArrayList<>();
    try (Connection c = Db.getConnection(); PreparedStatement ps = c.prepareStatement(sql.toString())) {
      int idx = 1;
      if (otherUserId != null) {
        ps.setLong(idx++, userId);
        ps.setLong(idx++, otherUserId);
        ps.setLong(idx++, otherUserId);
        ps.setLong(idx++, userId);
      } else if (groupId != null) {
        ps.setLong(idx++, groupId);
      }
      ps.setInt(idx++, limit);
      try (ResultSet rs = ps.executeQuery()) {
        while (rs.next()) {
          MessageRow msg = new MessageRow();
          msg.msgUid = rs.getString("msg_uid");
          msg.kind = rs.getString("kind");
          msg.senderId = rs.getLong("sender_id");
          msg.senderUsername = rs.getString("sender_username");
          msg.recipientUserId = rs.getObject("recipient_user_id", Long.class);
          msg.groupId = rs.getObject("group_id", Long.class);
          msg.ciphertext = rs.getString("ciphertext");
          msg.createdAt = rs.getTimestamp("created_at");
          list.add(msg);
        }
      }
    }
    return list;
  }
}
