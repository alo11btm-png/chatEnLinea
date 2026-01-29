package Servidor;

import DB.*;
import Protocolo.*;
import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.UnknownHostException;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.Map;
import javax.swing.JTextPane;

public class Servidor extends Thread {
  private ServerSocket server;
  private LinkedList<ConexionCliente> conexiones;
  private Map<String, ConexionCliente> usuariosConectados; // username -> conexion
  private JTextPane memo;
  private EventsDao eventsDao;

  public Servidor(JTextPane controlMemo, int puerto) {
    try {
      server = new ServerSocket(puerto);
      conexiones = new LinkedList<>();
      usuariosConectados = new HashMap<>();
      memo = controlMemo;
      eventsDao = new EventsDao();
    } catch (IOException ie) {
      System.out.println("Error! No se pudo abrir el socket del servidor.");
      System.exit(1);
    }

    try {
      InetAddress addr = InetAddress.getLocalHost();
      String ipAddr = addr.getHostAddress().toString();
      memo.setText("Dirección IP local: " + ipAddr);
      String hostname = addr.getHostName();
      memo.setText(memo.getText() + "\nHostname: " + hostname);
    } catch (UnknownHostException e) {
      e.printStackTrace();
    }
  }

  public void run() {
    while (true) {
      try {
        Socket client = server.accept();
        ConexionCliente conexion = new ConexionCliente(this, memo, client);
        conexiones.add(conexion);
        conexion.start();
      } catch (IOException ie) {
        break;
      }
    }
  }

  public void detener() {
    try {
      server.close();
    } catch (Exception e) {
    }
  }

  public synchronized void usuarioConectado(String username, ConexionCliente conexion) {
    usuariosConectados.put(username, conexion);
    eventsDao.log("CONNECTION", "Usuario conectado: " + username);
    String texto = memo.getText();
    memo.setText(texto + "\n" + username + " conectado!");
  }

  public synchronized void usuarioDesconectado(String username) {
    usuariosConectados.remove(username);
    eventsDao.log("DISCONNECTION", "Usuario desconectado: " + username);
    String texto = memo.getText();
    memo.setText(texto + "\n" + username + " desconectado!");
  }

  public synchronized ConexionCliente getConexionUsuario(String username) {
    return usuariosConectados.get(username);
  }

  public synchronized boolean estaConectado(String username) {
    return usuariosConectados.containsKey(username);
  }

  public void procesarMensaje(ConexionCliente conexion, WireMessage msg) {
    try {
      String tipo = msg.type;
      if (tipo == null) return;

      switch (tipo) {
        case "REGISTER":
          manejarRegistro(conexion, msg);
          break;
        case "LOGIN":
          manejarLogin(conexion, msg);
          break;
        case "LOGOUT":
          manejarLogout(conexion, msg);
          break;
        case "ADD_CONTACT":
          manejarAgregarContacto(conexion, msg);
          break;
        case "REMOVE_CONTACT":
          manejarEliminarContacto(conexion, msg);
          break;
        case "LIST_CONTACTS":
          manejarListarContactos(conexion, msg);
          break;
        case "DM":
          manejarDM(conexion, msg);
          break;
        case "GROUP_CREATE":
          manejarCrearGrupo(conexion, msg);
          break;
        case "GROUP_MESSAGE":
          manejarMensajeGrupo(conexion, msg);
          break;
        case "KEY_OFFER":
          manejarKeyOffer(conexion, msg);
          break;
        case "KEY_ANSWER":
          manejarKeyAnswer(conexion, msg);
          break;
        case "ACK_DELIVERED":
          manejarAckDelivered(conexion, msg);
          break;
        case "ACK_READ":
          manejarAckRead(conexion, msg);
          break;
        case "GET_HISTORY":
          manejarGetHistory(conexion, msg);
          break;
        default:
          enviarError(conexion, "Tipo de mensaje desconocido: " + tipo);
      }
    } catch (Exception e) {
      e.printStackTrace();
      enviarError(conexion, "Error procesando mensaje: " + e.getMessage());
    }
  }

  private void manejarRegistro(ConexionCliente conexion, WireMessage msg) {
    try {
      String username = (String) msg.payload.get("username");
      String password = (String) msg.payload.get("password");
      String displayName = (String) msg.payload.get("displayName");

      if (username == null || password == null) {
        enviarError(conexion, "Faltan username o password");
        return;
      }

      UsersDao dao = new UsersDao();
      if (dao.findByUsername(username) != null) {
        enviarError(conexion, "Usuario ya existe");
        return;
      }

      long userId = dao.register(username, password.toCharArray(), displayName);
      eventsDao.log("REGISTER", "Usuario registrado: " + username);

      WireMessage resp = WireMessage.of("REGISTER_OK");
      resp.payload.put("userId", String.valueOf(userId));
      conexion.enviar(JsonCodec.toJson(resp));
    } catch (Exception e) {
      enviarError(conexion, "Error en registro: " + e.getMessage());
    }
  }

  private void manejarLogin(ConexionCliente conexion, WireMessage msg) {
    try {
      String username = (String) msg.payload.get("username");
      String password = (String) msg.payload.get("password");

      if (username == null || password == null) {
        enviarError(conexion, "Faltan username o password");
        return;
      }

      UsersDao dao = new UsersDao();
      if (!dao.verifyLogin(username, password.toCharArray())) {
        enviarError(conexion, "Credenciales inválidas");
        return;
      }

      UsersDao.UserRow user = dao.findByUsername(username);
      if (user == null) {
        enviarError(conexion, "Usuario no encontrado");
        return;
      }

      if (estaConectado(username)) {
        enviarError(conexion, "Usuario ya conectado");
        return;
      }

      conexion.setUsuario(username, user.id);
      usuarioConectado(username, conexion);

      // Enviar mensajes offline
      MessagesDao msgDao = new MessagesDao();
      var offline = msgDao.getUndeliveredMessages(user.id);
      for (var m : offline) {
        WireMessage dm = WireMessage.of("DM");
        dm.from = m.senderUsername;
        dm.to = username;
        dm.ts = m.createdAt.getTime();
        dm.payload.put("ciphertext", m.ciphertext);
        dm.payload.put("msgUid", m.msgUid);
        conexion.enviar(JsonCodec.toJson(dm));
        msgDao.markDelivered(m.msgUid, user.id);
      }

      // Enviar lista de contactos
      manejarListarContactos(conexion, msg);

      WireMessage resp = WireMessage.of("LOGIN_OK");
      resp.payload.put("userId", String.valueOf(user.id));
      resp.payload.put("username", username);
      conexion.enviar(JsonCodec.toJson(resp));

      eventsDao.log("LOGIN", "Usuario inició sesión: " + username);
    } catch (Exception e) {
      enviarError(conexion, "Error en login: " + e.getMessage());
      e.printStackTrace();
    }
  }

  private void manejarLogout(ConexionCliente conexion, WireMessage msg) {
    String username = conexion.getUsername();
    if (username != null) {
      usuarioDesconectado(username);
    }
    conexion.cerrar();
  }

  private void manejarAgregarContacto(ConexionCliente conexion, WireMessage msg) {
    try {
      String contactUsername = (String) msg.payload.get("contactUsername");
      if (contactUsername == null) {
        enviarError(conexion, "Falta contactUsername");
        return;
      }

      UsersDao usersDao = new UsersDao();
      UsersDao.UserRow contact = usersDao.findByUsername(contactUsername);
      if (contact == null) {
        enviarError(conexion, "Contacto no encontrado");
        return;
      }

      ContactsDao contactsDao = new ContactsDao();
      contactsDao.addContact(conexion.getUserId(), contact.id);

      WireMessage resp = WireMessage.of("ADD_CONTACT_OK");
      conexion.enviar(JsonCodec.toJson(resp));
    } catch (Exception e) {
      enviarError(conexion, "Error agregando contacto: " + e.getMessage());
    }
  }

  private void manejarEliminarContacto(ConexionCliente conexion, WireMessage msg) {
    try {
      String contactUsername = (String) msg.payload.get("contactUsername");
      if (contactUsername == null) {
        enviarError(conexion, "Falta contactUsername");
        return;
      }

      UsersDao usersDao = new UsersDao();
      UsersDao.UserRow contact = usersDao.findByUsername(contactUsername);
      if (contact == null) {
        enviarError(conexion, "Contacto no encontrado");
        return;
      }

      ContactsDao contactsDao = new ContactsDao();
      contactsDao.removeContact(conexion.getUserId(), contact.id);

      WireMessage resp = WireMessage.of("REMOVE_CONTACT_OK");
      conexion.enviar(JsonCodec.toJson(resp));
    } catch (Exception e) {
      enviarError(conexion, "Error eliminando contacto: " + e.getMessage());
    }
  }

  private void manejarListarContactos(ConexionCliente conexion, WireMessage msg) {
    try {
      ContactsDao contactsDao = new ContactsDao();
      var contacts = contactsDao.listContacts(conexion.getUserId());

      WireMessage resp = WireMessage.of("LIST_CONTACTS_OK");
      StringBuilder sb = new StringBuilder();
      for (var c : contacts) {
        if (sb.length() > 0) sb.append(",");
        sb.append(c.username).append(":").append(estaConectado(c.username) ? "ONLINE" : "OFFLINE");
      }
      resp.payload.put("contacts", sb.toString());
      conexion.enviar(JsonCodec.toJson(resp));
    } catch (Exception e) {
      enviarError(conexion, "Error listando contactos: " + e.getMessage());
    }
  }

  private void manejarDM(ConexionCliente conexion, WireMessage msg) {
    try {
      String to = msg.to;
      String ciphertext = (String) msg.payload.get("ciphertext");
      if (to == null || ciphertext == null) {
        enviarError(conexion, "Faltan destinatario o ciphertext");
        return;
      }

      UsersDao usersDao = new UsersDao();
      UsersDao.UserRow recipient = usersDao.findByUsername(to);
      if (recipient == null) {
        enviarError(conexion, "Destinatario no encontrado");
        return;
      }

      MessagesDao msgDao = new MessagesDao();
      String msgUid = msgDao.storeMessage("DM", conexion.getUserId(), recipient.id, null, ciphertext);

      ConexionCliente dest = getConexionUsuario(to);
      if (dest != null) {
        // Usuario online: entregar inmediatamente
        msg.from = conexion.getUsername();
        msg.to = to;
        msg.ts = System.currentTimeMillis();
        msg.payload.put("msgUid", msgUid);
        dest.enviar(JsonCodec.toJson(msg));
        msgDao.markDelivered(msgUid, recipient.id);
      }
      // Si está offline, ya está guardado en BD

      eventsDao.log("MESSAGE", "DM de " + conexion.getUsername() + " a " + to);
    } catch (Exception e) {
      enviarError(conexion, "Error enviando DM: " + e.getMessage());
      e.printStackTrace();
    }
  }

  private void manejarCrearGrupo(ConexionCliente conexion, WireMessage msg) {
    try {
      String groupName = (String) msg.payload.get("groupName");
      if (groupName == null) {
        enviarError(conexion, "Falta groupName");
        return;
      }

      GroupsDao groupsDao = new GroupsDao();
      long groupId = groupsDao.createGroup(groupName, conexion.getUserId());

      WireMessage resp = WireMessage.of("GROUP_CREATE_OK");
      resp.payload.put("groupId", String.valueOf(groupId));
      conexion.enviar(JsonCodec.toJson(resp));
    } catch (Exception e) {
      enviarError(conexion, "Error creando grupo: " + e.getMessage());
    }
  }

  private void manejarMensajeGrupo(ConexionCliente conexion, WireMessage msg) {
    try {
      String groupIdStr = (String) msg.payload.get("groupId");
      String ciphertext = (String) msg.payload.get("ciphertext");
      if (groupIdStr == null || ciphertext == null) {
        enviarError(conexion, "Faltan groupId o ciphertext");
        return;
      }

      long groupId = Long.parseLong(groupIdStr);
      GroupsDao groupsDao = new GroupsDao();
      var memberIds = groupsDao.getGroupMemberIds(groupId);

      MessagesDao msgDao = new MessagesDao();
      String msgUid = msgDao.storeMessage("GROUP", conexion.getUserId(), null, groupId, ciphertext);

      msg.from = conexion.getUsername();
      msg.ts = System.currentTimeMillis();
      msg.payload.put("msgUid", msgUid);
      msg.payload.put("groupId", groupIdStr);

      // Enviar a todos los miembros conectados
      UsersDao usersDao = new UsersDao();
      for (long memberId : memberIds) {
        if (memberId == conexion.getUserId()) continue; // No enviar al remitente
        UsersDao.UserRow member = usersDao.findById(memberId);
        if (member != null) {
          ConexionCliente dest = getConexionUsuario(member.username);
          if (dest != null) {
            dest.enviar(JsonCodec.toJson(msg));
            msgDao.markDelivered(msgUid, memberId);
          }
        }
      }

      eventsDao.log("MESSAGE", "Mensaje de grupo de " + conexion.getUsername() + " a grupo " + groupId);
    } catch (Exception e) {
      enviarError(conexion, "Error enviando mensaje de grupo: " + e.getMessage());
      e.printStackTrace();
    }
  }

  private void manejarKeyOffer(ConexionCliente conexion, WireMessage msg) {
    String to = msg.to;
    ConexionCliente dest = getConexionUsuario(to);
    if (dest != null) {
      dest.enviar(JsonCodec.toJson(msg));
    } else {
      enviarError(conexion, "Usuario no conectado");
    }
  }

  private void manejarKeyAnswer(ConexionCliente conexion, WireMessage msg) {
    String to = msg.to;
    ConexionCliente dest = getConexionUsuario(to);
    if (dest != null) {
      dest.enviar(JsonCodec.toJson(msg));
    } else {
      enviarError(conexion, "Usuario no conectado");
    }
  }

  private void manejarAckDelivered(ConexionCliente conexion, WireMessage msg) {
    try {
      String msgUid = (String) msg.payload.get("msgUid");
      if (msgUid != null) {
        MessagesDao msgDao = new MessagesDao();
        msgDao.markDelivered(msgUid, conexion.getUserId());
      }
    } catch (Exception e) {
      e.printStackTrace();
    }
  }

  private void manejarAckRead(ConexionCliente conexion, WireMessage msg) {
    try {
      String msgUid = (String) msg.payload.get("msgUid");
      if (msgUid != null) {
        MessagesDao msgDao = new MessagesDao();
        msgDao.markRead(msgUid, conexion.getUserId());
      }
    } catch (Exception e) {
      e.printStackTrace();
    }
  }

  private void manejarGetHistory(ConexionCliente conexion, WireMessage msg) {
    try {
      String otherUser = (String) msg.payload.get("otherUser");
      String groupIdStr = (String) msg.payload.get("groupId");
      int limit = 50;
      if (msg.payload.get("limit") != null) {
        limit = Integer.parseInt(msg.payload.get("limit").toString());
      }

      MessagesDao msgDao = new MessagesDao();
      Long otherUserId = null;
      if (otherUser != null) {
        UsersDao usersDao = new UsersDao();
        UsersDao.UserRow u = usersDao.findByUsername(otherUser);
        if (u != null) otherUserId = u.id;
      }
      Long groupId = groupIdStr != null ? Long.parseLong(groupIdStr) : null;

      var history = msgDao.getHistory(conexion.getUserId(), otherUserId, groupId, limit);

      WireMessage resp = WireMessage.of("HISTORY_OK");
      StringBuilder sb = new StringBuilder();
      for (var m : history) {
        if (sb.length() > 0) sb.append("|");
        sb.append(m.msgUid).append(";").append(m.senderUsername).append(";")
          .append(m.ciphertext).append(";").append(m.createdAt.getTime());
      }
      resp.payload.put("history", sb.toString());
      conexion.enviar(JsonCodec.toJson(resp));
    } catch (Exception e) {
      enviarError(conexion, "Error obteniendo historial: " + e.getMessage());
    }
  }

  private void enviarError(ConexionCliente conexion, String error) {
    try {
      WireMessage resp = WireMessage.of("ERROR");
      resp.payload.put("message", error);
      conexion.enviar(JsonCodec.toJson(resp));
    } catch (Exception e) {
      e.printStackTrace();
    }
  }
}
