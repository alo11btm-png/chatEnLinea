package DB;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class GroupsDao {
  public static class GroupInfo {
    public long id;
    public String name;
    public long ownerId;
  }

  public long createGroup(String name, long ownerId) throws Exception {
    String sql = "INSERT INTO groups(name, owner_id) VALUES (?,?)";
    try (Connection c = Db.getConnection(); PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
      ps.setString(1, name);
      ps.setLong(2, ownerId);
      ps.executeUpdate();
      try (ResultSet keys = ps.getGeneratedKeys()) {
        if (keys.next()) {
          long groupId = keys.getLong(1);
          addMember(groupId, ownerId, "OWNER");
          return groupId;
        }
      }
    }
    throw new IllegalStateException("No se pudo crear el grupo.");
  }

  public void addMember(long groupId, long userId, String role) throws Exception {
    String sql = "INSERT INTO group_members(group_id, user_id, role) VALUES (?,?,?) " +
                 "ON DUPLICATE KEY UPDATE role = ?";
    try (Connection c = Db.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
      ps.setLong(1, groupId);
      ps.setLong(2, userId);
      ps.setString(3, role);
      ps.setString(4, role);
      ps.executeUpdate();
    }
  }

  public void removeMember(long groupId, long userId) throws Exception {
    String sql = "DELETE FROM group_members WHERE group_id = ? AND user_id = ?";
    try (Connection c = Db.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
      ps.setLong(1, groupId);
      ps.setLong(2, userId);
      ps.executeUpdate();
    }
  }

  public List<GroupInfo> listUserGroups(long userId) throws Exception {
    String sql = "SELECT g.id, g.name, g.owner_id FROM groups g " +
                 "JOIN group_members gm ON g.id = gm.group_id WHERE gm.user_id = ?";
    List<GroupInfo> list = new ArrayList<>();
    try (Connection c = Db.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
      ps.setLong(1, userId);
      try (ResultSet rs = ps.executeQuery()) {
        while (rs.next()) {
          GroupInfo gi = new GroupInfo();
          gi.id = rs.getLong("id");
          gi.name = rs.getString("name");
          gi.ownerId = rs.getLong("owner_id");
          list.add(gi);
        }
      }
    }
    return list;
  }

  public List<Long> getGroupMemberIds(long groupId) throws Exception {
    String sql = "SELECT user_id FROM group_members WHERE group_id = ?";
    List<Long> list = new ArrayList<>();
    try (Connection c = Db.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
      ps.setLong(1, groupId);
      try (ResultSet rs = ps.executeQuery()) {
        while (rs.next()) {
          list.add(rs.getLong("user_id"));
        }
      }
    }
    return list;
  }
}
