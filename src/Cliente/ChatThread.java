package Cliente;

import Protocolo.*;
import java.io.DataInputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import javax.swing.JTextPane;
import javax.swing.SwingUtilities;

public class ChatThread extends Thread {
  private DataInputStream streamIn;
  private JTextPane textPane;
  private ChatClient client;
  private ClienteForm form;
  private SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm:ss");

  public ChatThread(DataInputStream is, JTextPane tp, ChatClient client) {
    streamIn = is;
    textPane = tp;
    this.client = client;
  }

  public void setForm(ClienteForm form) {
    this.form = form;
  }

  public void run() {
    textPane.setText("Conectado al servidor...");
    while (true) {
      try {
        String str = streamIn.readUTF();
        WireMessage msg = JsonCodec.fromJson(str);
        procesarMensaje(msg);
      } catch (Exception ex) {
        SwingUtilities.invokeLater(() -> {
          textPane.setText(textPane.getText() + "\n\nDesconectado del servidor.");
        });
        break;
      }
    }
  }

  private void procesarMensaje(WireMessage msg) {
    SwingUtilities.invokeLater(() -> {
      String tipo = msg.type;
      if (tipo == null) return;

      try {
        switch (tipo) {
        case "LOGIN_OK":
          String userIdStr = (String) msg.payload.get("userId");
          String username = (String) msg.payload.get("username");
          if (userIdStr != null && username != null) {
            client.setUsuario(username, Long.parseLong(userIdStr));
            textPane.setText(textPane.getText() + "\n✓ Login exitoso como " + username);
            if (form != null) {
              form.setLoggedIn(true);
            }
          }
          break;
        case "REGISTER_OK":
          textPane.setText(textPane.getText() + "\n✓ Registro exitoso");
          break;
        case "ERROR":
          String error = (String) msg.payload.get("message");
          textPane.setText(textPane.getText() + "\n✗ Error: " + error);
          break;
        case "KEY_OFFER":
          // Recibimos una oferta de clave, responder con nuestra clave
          if (form != null && form.getE2ESession() != null) {
            String remitente = msg.from;
            String publicKey = (String) msg.payload.get("publicKey");
            try {
              String nuestraClave = form.getE2ESession().procesarKeyOffer(remitente, publicKey);
              WireMessage keyAnswer = WireMessage.of("KEY_ANSWER");
              keyAnswer.from = client.getUsername();
              keyAnswer.to = remitente;
              keyAnswer.payload.put("publicKey", nuestraClave);
              client.enviarMensaje(keyAnswer);
            } catch (Exception e) {
              textPane.setText(textPane.getText() + "\n✗ Error procesando KEY_OFFER: " + e.getMessage());
            }
          }
          break;
        case "KEY_ANSWER":
          // Recibimos la respuesta de clave, ahora podemos cifrar
          if (form != null && form.getE2ESession() != null) {
            String destinatario = msg.from;
            String publicKey = (String) msg.payload.get("publicKey");
            try {
              form.getE2ESession().procesarKeyAnswer(destinatario, publicKey);
              textPane.setText(textPane.getText() + "\n✓ Intercambio de claves completado con " + destinatario);
            } catch (Exception e) {
              textPane.setText(textPane.getText() + "\n✗ Error procesando KEY_ANSWER: " + e.getMessage());
            }
          }
          break;
        case "DM":
        case "GROUP":
          mostrarMensaje(msg);
          // Enviar ACK de entrega
          WireMessage ack = WireMessage.of("ACK_DELIVERED");
          ack.from = client.getUsername();
          ack.payload.put("msgUid", (String) msg.payload.get("msgUid"));
          client.enviarMensaje(ack);
          break;
        case "LIST_CONTACTS_OK":
          String contacts = (String) msg.payload.get("contacts");
          if (form != null && contacts != null) {
            form.actualizarContactos(contacts);
          } else if (contacts != null && !contacts.isEmpty()) {
            textPane.setText(textPane.getText() + "\n\nContactos:\n" + contacts.replace(",", "\n"));
          }
          break;
        default:
          textPane.setText(textPane.getText() + "\n[" + tipo + "] " + msg.payload);
        }
      } catch (Exception e) {
        textPane.setText(textPane.getText() + "\n✗ Error procesando mensaje: " + e.getMessage());
        e.printStackTrace();
      }
    });
  }

  private void mostrarMensaje(WireMessage msg) {
    String hora = timeFormat.format(new Date(msg.ts > 0 ? msg.ts : System.currentTimeMillis()));
    String remitente = msg.from != null ? msg.from : "Desconocido";
    String ciphertext = (String) msg.payload.get("ciphertext");
    
    try {
      String plaintext = "[mensaje cifrado - no se pudo descifrar]";
      if (form != null && form.getE2ESession() != null && ciphertext != null) {
        if (form.getE2ESession().tieneClaveCompartida(remitente)) {
          plaintext = form.getE2ESession().descifrarMensaje(remitente, ciphertext);
        } else {
          plaintext = "[esperando intercambio de claves...]";
        }
      }
      textPane.setText(textPane.getText() + "\n" + hora + " " + remitente + ": " + plaintext);
    } catch (Exception e) {
      textPane.setText(textPane.getText() + "\n" + hora + " " + remitente + ": [error descifrando: " + e.getMessage() + "]");
    }
  }
}
