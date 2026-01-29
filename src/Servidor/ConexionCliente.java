package Servidor;

import Protocolo.*;
import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.net.Socket;
import javax.swing.JTextPane;

public class ConexionCliente extends Thread {
  private Servidor servidor;
  private Socket socket;
  private DataOutputStream clientOut;
  private DataInputStream clientIn;
  private JTextPane memo;
  private String username;
  private long userId;

  public ConexionCliente(Servidor serv, JTextPane controlMemo, Socket s) {
    servidor = serv;
    socket = s;
    memo = controlMemo;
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

  public void run() {
    try {
      String anteriores = memo.getText();
      memo.setText(anteriores + "\n" + socket.getInetAddress() + " conectado!");

      clientOut = new DataOutputStream(socket.getOutputStream());
      clientIn = new DataInputStream(new BufferedInputStream(socket.getInputStream()));

      while (true) {
        try {
          String linea = clientIn.readUTF();
          WireMessage msg = JsonCodec.fromJson(linea);
          servidor.procesarMensaje(this, msg);
        } catch (Exception e) {
          // Cliente desconectado
          if (username != null) {
            servidor.usuarioDesconectado(username);
          }
          break;
        }
      }
    } catch (Exception e) {
      if (username != null) {
        servidor.usuarioDesconectado(username);
      }
    } finally {
      cerrar();
    }
  }

  public void enviar(String mensaje) {
    try {
      clientOut.writeUTF(mensaje);
    } catch (Exception ex) {
      // Cliente desconectado
    }
  }

  public void cerrar() {
    try {
      if (socket != null && !socket.isClosed()) {
        socket.close();
      }
    } catch (Exception e) {
    }
  }
}
