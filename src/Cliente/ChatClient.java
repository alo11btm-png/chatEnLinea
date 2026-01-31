package Cliente;

import Protocolo.*;
import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.net.Socket;

public class ChatClient {
  private Socket client;
  private DataOutputStream streamOut;
  private DataInputStream streamIn;
  private ChatThread thread;
  private String username;
  private long userId;
  private ClienteForm form;

  public ChatClient(String host, int puerto) {
    try {
      client = new Socket(host, puerto);
      streamOut = new DataOutputStream(client.getOutputStream());
      streamIn = new DataInputStream(new BufferedInputStream(client.getInputStream()));

      thread = new ChatThread(streamIn, this);
      // No iniciamos el thread hasta que se haya configurado el form
    } catch (Exception ex) {
      throw new RuntimeException("Error conectando al servidor: " + ex.getMessage(), ex);
    }
  }

  public void setForm(ClienteForm form) {
    System.out.println("ChatClient.setForm llamado con form: " + (form != null ? "no null" : "null"));
    this.form = form;
    if (thread != null) {
      System.out.println("Configurando thread con form");
      thread.setForm(form);
      
      // Iniciar el thread solo si no está iniciado
      if (!thread.isAlive()) {
        System.out.println("Iniciando thread");
        thread.start();
      }
    } else {
      System.out.println("ERROR: thread es null en ChatClient.setForm");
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
  
  public ClienteForm getForm() {
    return form;
  }

  public void enviarMensaje(WireMessage msg) {
    try {
      String json = JsonCodec.toJson(msg);
      streamOut.writeUTF(json);
    } catch (Exception ex) {
      if (form != null) {
        form.onError("Error enviando mensaje: " + ex.getMessage());
      }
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
