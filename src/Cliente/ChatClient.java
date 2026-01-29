package Cliente;

import Protocolo.*;
import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.net.Socket;
import javax.swing.JTextPane;

public class ChatClient {
  private Socket client;
  private DataOutputStream streamOut;
  private DataInputStream streamIn;
  private ChatThread thread;
  private String username;
  private long userId;
  private JTextPane textPane;

  public ChatClient(String host, int puerto, JTextPane textPane) {
    this.textPane = textPane;
    try {
      client = new Socket(host, puerto);
      streamOut = new DataOutputStream(client.getOutputStream());
      streamIn = new DataInputStream(new BufferedInputStream(client.getInputStream()));

      thread = new ChatThread(streamIn, textPane, this);
      thread.start();
    } catch (Exception ex) {
      textPane.setText(textPane.getText() + "\n\nFalla la conexión: " + ex.getMessage());
    }
  }

  public void setForm(ClienteForm form) {
    if (thread != null) {
      thread.setForm(form);
    }
  }

  public void setUsuario(String username, long userId) {
    this.username = username;
    this.userId = userId;
  }

  public String getUsername() {
    return username;
  }

  public long getUserId() {
    return userId;
  }

  public void enviarMensaje(WireMessage msg) {
    try {
      String json = JsonCodec.toJson(msg);
      streamOut.writeUTF(json);
    } catch (Exception ex) {
      textPane.setText(textPane.getText() + "\nError enviando: " + ex.getMessage());
    }
  }

  public boolean desconectar() {
    try {
      if (username != null) {
        WireMessage msg = WireMessage.of("LOGOUT");
        msg.from = username;
        enviarMensaje(msg);
      }
      client.close();
      return true;
    } catch (Exception ex) {
      return false;
    }
  }
}
