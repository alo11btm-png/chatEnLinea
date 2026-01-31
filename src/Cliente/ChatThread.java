package Cliente;

import Protocolo.*;
import java.io.DataInputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import javax.swing.SwingUtilities;

public class ChatThread extends Thread {
  private DataInputStream streamIn;
  private ChatClient client;
  private ClienteForm form;
  private SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm:ss");

  public ChatThread(DataInputStream is, ChatClient client) {
    streamIn = is;
    this.client = client;
  }

  public void setForm(ClienteForm form) {
    this.form = form;
  }

  public void run() {
    while (true) {
      try {
        String str = streamIn.readUTF();
        WireMessage msg = JsonCodec.fromJson(str);
        procesarMensaje(msg);
      } catch (Exception ex) {
        // Cliente desconectado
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
            if (form != null) {
              System.out.println("Recibido LOGIN_OK para usuario: " + username);
              form.onLoginSuccessCallback(username, Long.parseLong(userIdStr));
            } else {
              System.out.println("ERROR: form es null en ChatThread al recibir LOGIN_OK");
            }
          } else {
            System.out.println("ERROR: userId o username es null en mensaje LOGIN_OK");
          }
          break;
        case "REGISTER_OK":
          if (form != null) {
            form.onRegisterSuccess();
          }
          break;
        case "ERROR":
          String error = (String) msg.payload.get("message");
          if (form != null) {
            form.onError(error);
          }
          break;
        case "KEY_OFFER":
          // Recibimos una oferta de clave, responder con nuestra clave
          System.out.println("Recibido KEY_OFFER de " + msg.from);
          if (form != null && form.getConversacionesForm() != null) {
            ConversacionesForm convForm = form.getConversacionesForm();
            E2ESession e2e = convForm.getE2ESession();
            if (e2e != null) {
              String remitente = msg.from;
              String publicKey = (String) msg.payload.get("publicKey");
              try {
                System.out.println("Procesando KEY_OFFER de " + remitente);
                String nuestraClave = e2e.procesarKeyOffer(remitente, publicKey);
                
                System.out.println("Enviando KEY_ANSWER a " + remitente);
                WireMessage keyAnswer = WireMessage.of("KEY_ANSWER");
                keyAnswer.from = client.getUsername();
                keyAnswer.to = remitente;
                keyAnswer.payload.put("publicKey", nuestraClave);
                client.enviarMensaje(keyAnswer);
                
                // Notificar que se recibió una solicitud de intercambio de claves
                form.onMensajeRecibido("Sistema", "Recibida solicitud de intercambio de claves de " + remitente, System.currentTimeMillis());
              } catch (Exception e) {
                System.out.println("ERROR procesando KEY_OFFER: " + e.getMessage());
                e.printStackTrace();
                if (form != null) {
                  form.onError("Error procesando KEY_OFFER: " + e.getMessage());
                }
              }
            } else {
              System.out.println("ERROR: e2e es null");
            }
          } else {
            System.out.println("ERROR: form o conversacionesForm es null");
          }
          break;
        case "KEY_ANSWER":
          // Recibimos la respuesta de clave, ahora podemos cifrar
          System.out.println("Recibido KEY_ANSWER de " + msg.from);
          if (form != null && form.getConversacionesForm() != null) {
            ConversacionesForm convForm = form.getConversacionesForm();
            E2ESession e2e = convForm.getE2ESession();
            if (e2e != null) {
              String destinatario = msg.from;
              String publicKey = (String) msg.payload.get("publicKey");
              try {
                System.out.println("Procesando KEY_ANSWER de " + destinatario);
                e2e.procesarKeyAnswer(destinatario, publicKey);
                System.out.println("Intercambio de claves completado con " + destinatario);
                
                // Notificar que el intercambio está completo
                form.onMensajeRecibido("Sistema", "✓ Intercambio de claves completado con " + destinatario, System.currentTimeMillis());
                
                // Buscar mensajes pendientes para este destinatario y enviarlos
                convForm.enviarMensajesPendientes(destinatario);
              } catch (Exception e) {
                System.out.println("ERROR procesando KEY_ANSWER: " + e.getMessage());
                e.printStackTrace();
                if (form != null) {
                  form.onError("Error procesando KEY_ANSWER: " + e.getMessage());
                }
              }
            } else {
              System.out.println("ERROR: e2e es null");
            }
          } else {
            System.out.println("ERROR: form o conversacionesForm es null");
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
        case "ADD_CONTACT_OK":
          System.out.println("Contacto agregado correctamente");
          // Solicitar la lista actualizada de contactos
          if (client != null && client.getUsername() != null) {
            WireMessage listMsg = WireMessage.of("LIST_CONTACTS");
            listMsg.from = client.getUsername();
            client.enviarMensaje(listMsg);
          }
          break;
        case "REMOVE_CONTACT_OK":
          System.out.println("Contacto eliminado correctamente");
          // Solicitar la lista actualizada de contactos
          if (client != null && client.getUsername() != null) {
            WireMessage listMsg = WireMessage.of("LIST_CONTACTS");
            listMsg.from = client.getUsername();
            client.enviarMensaje(listMsg);
          }
          break;
        case "LIST_CONTACTS_OK":
          String contacts = (String) msg.payload.get("contacts");
          if (form != null && contacts != null) {
            System.out.println("Lista de contactos recibida: " + contacts);
            form.onContactosList(contacts);
          }
          break;
        case "HISTORY_OK":
          procesarHistorial(msg);
          break;
        default:
          System.out.println("Mensaje desconocido recibido: " + tipo);
          break;
        }
      } catch (Exception e) {
        if (form != null) {
          form.onError("Error procesando mensaje: " + e.getMessage());
        }
        e.printStackTrace();
      }
    });
  }

  private void mostrarMensaje(WireMessage msg) {
    System.out.println("ChatThread.mostrarMensaje()");
    String remitente = msg.from != null ? msg.from : "Desconocido";
    String ciphertext = (String) msg.payload.get("ciphertext");
    long timestamp = msg.ts > 0 ? msg.ts : System.currentTimeMillis();
    
    System.out.println("Mensaje recibido de: " + remitente);
    
    try {
      String plaintext = "[mensaje cifrado - no se pudo descifrar]";
      if (form != null && form.getConversacionesForm() != null) {
        ConversacionesForm convForm = form.getConversacionesForm();
        E2ESession e2e = convForm.getE2ESession();
        if (e2e != null && ciphertext != null) {
          System.out.println("Intentando descifrar mensaje de " + remitente);
          if (e2e.tieneClaveCompartida(remitente)) {
            System.out.println("Descifrando mensaje con clave compartida");
            plaintext = e2e.descifrarMensaje(remitente, ciphertext);
            System.out.println("Mensaje descifrado correctamente");
          } else {
            System.out.println("No hay clave compartida con " + remitente + ", esperando intercambio");
            plaintext = "[esperando intercambio de claves...]";
          }
        } else {
          System.out.println("Error: e2e es null o ciphertext es null");
        }
      } else {
        System.out.println("Error: form es null o conversacionesForm es null");
      }
      
      // Notificar al form para que agregue el mensaje
      if (form != null) {
        System.out.println("Agregando mensaje a la interfaz: " + plaintext);
        form.onMensajeRecibido(remitente, plaintext, timestamp);
      } else {
        System.out.println("Error: form es null, no se puede mostrar el mensaje");
      }
    } catch (Exception e) {
      System.out.println("ERROR descifrando mensaje: " + e.getMessage());
      e.printStackTrace();
      if (form != null) {
        form.onMensajeRecibido(remitente, "[error descifrando: " + e.getMessage() + "]", timestamp);
      }
    }
  }

  private void procesarHistorial(WireMessage msg) {
    try {
      String historyStr = (String) msg.payload.get("history");
      String otherUser = (String) msg.payload.get("otherUser");
      
      if (historyStr == null || historyStr.isEmpty()) {
        return;
      }

      List<ConversacionesForm.MensajeChat> mensajes = new ArrayList<>();
      String[] parts = historyStr.split("\\|");
      
      for (String part : parts) {
        if (part.isEmpty()) continue;
        String[] fields = part.split(";");
        if (fields.length >= 4) {
          String msgUid = fields[0];
          String senderUsername = fields[1];
          String ciphertext = fields[2];
          long timestamp = Long.parseLong(fields[3]);
          
          // Descifrar mensaje
          String plaintext = "[no se pudo descifrar]";
          if (form != null && form.getConversacionesForm() != null) {
            ConversacionesForm convForm = form.getConversacionesForm();
            E2ESession e2e = convForm.getE2ESession();
            if (e2e != null && e2e.tieneClaveCompartida(senderUsername)) {
              try {
                plaintext = e2e.descifrarMensaje(senderUsername, ciphertext);
              } catch (Exception e) {
                plaintext = "[error descifrando]";
              }
            }
          }
          
          mensajes.add(new ConversacionesForm.MensajeChat(senderUsername, plaintext, timestamp));
        }
      }
      
      if (form != null) {
        form.onHistorialRecibido(otherUser, mensajes);
      }
    } catch (Exception e) {
      if (form != null) {
        form.onError("Error procesando historial: " + e.getMessage());
      }
      e.printStackTrace();
    }
  }
}
