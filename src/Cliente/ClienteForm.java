package Cliente;

import Protocolo.*;
import java.awt.EventQueue;
import javax.swing.JFrame;
import javax.swing.UIManager;
import javax.swing.SwingUtilities;

/**
 * Clase principal que orquesta las interfaces del cliente.
 * Muestra primero LoginForm, y luego ConversacionesForm al hacer login exitoso.
 */
public class ClienteForm {
  private LoginForm loginForm;
  private ConversacionesForm conversacionesForm;
  private ContactosForm contactosForm;
  private ChatClient client;
  private E2ESession e2eSession;

  public static void main(String[] args) {
    EventQueue.invokeLater(new Runnable() {
      public void run() {
        try {
          UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
          ClienteForm app = new ClienteForm();
          app.iniciar();
        } catch (Exception e) {
          e.printStackTrace();
        }
      }
    });
  }

  public ClienteForm() {
    try {
      e2eSession = new E2ESession();
    } catch (Exception e) {
      e.printStackTrace();
    }
  }

  public void iniciar() {
    System.out.println("ClienteForm.iniciar()");
    // Mostrar ventana de login
    loginForm = new LoginForm(null);
    System.out.println("Configurando loginForm con ClienteForm");
    loginForm.setClienteForm(this);
    loginForm.setVisible(true);
  }

  public void onLoginSuccess(String username, long userId, ChatClient client) {
    System.out.println("ClienteForm.onLoginSuccess para: " + username);
    this.client = client;
    
    // Configurar el ChatThread para que se comunique con las nuevas interfaces
    if (client != null) {
      System.out.println("Configurando ChatThread con ClienteForm");
      client.setForm(this);
    } else {
      System.out.println("ERROR: client es null en ClienteForm.onLoginSuccess");
    }
    
    // Cerrar login form
    if (loginForm != null) {
      System.out.println("Cerrando loginForm");
      loginForm.dispose();
    }
    
    // Abrir ventana de conversaciones
    System.out.println("Abriendo ventana de conversaciones");
    try {
      SwingUtilities.invokeLater(() -> {
        try {
          System.out.println("Creando ConversacionesForm");
          conversacionesForm = new ConversacionesForm(client, e2eSession);
          System.out.println("Mostrando ConversacionesForm");
          conversacionesForm.setVisible(true);
        } catch (Exception e) {
          System.out.println("ERROR al crear ConversacionesForm: " + e.getMessage());
          e.printStackTrace();
        }
      });
    } catch (Exception e) {
      System.out.println("ERROR en invokeLater: " + e.getMessage());
      e.printStackTrace();
    }
  }

  // Métodos para que ChatThread se comunique con las interfaces
  public void onRegisterSuccess() {
    if (loginForm != null) {
      loginForm.onRegisterSuccess();
    }
  }

  public void onLoginSuccessCallback(String username, long userId) {
    System.out.println("onLoginSuccessCallback llamado para: " + username);
    if (loginForm != null && loginForm.getClient() != null) {
      System.out.println("Llamando a loginForm.onLoginSuccess");
      loginForm.onLoginSuccess(username, userId);
    } else {
      System.out.println("ERROR: loginForm es null o no tiene cliente en onLoginSuccessCallback");
      // Si el loginForm es null, intentamos abrir directamente la ventana de conversaciones
      if (loginForm == null && client != null) {
        System.out.println("Intentando abrir conversaciones directamente");
        onLoginSuccess(username, userId, client);
      }
    }
  }

  public void onError(String error) {
    if (loginForm != null) {
      loginForm.onError(error);
    }
  }

  public void onContactosList(String contactsStr) {
    System.out.println("ClienteForm.onContactosList recibido: " + contactsStr);
    if (contactosForm != null && contactosForm.isVisible()) {
      System.out.println("Actualizando contactos en contactosForm");
      contactosForm.actualizarContactos(contactsStr);
    } else {
      System.out.println("contactosForm es null o no está visible");
    }
    // También actualizar conversaciones para mostrar contactos disponibles
    if (conversacionesForm != null) {
      System.out.println("Actualizando contactos en conversacionesForm");
      conversacionesForm.actualizarContactosParaConversaciones(contactsStr);
    } else {
      System.out.println("conversacionesForm es null");
    }
  }

  public void onMensajeRecibido(String remitente, String texto, long timestamp) {
    if (conversacionesForm != null) {
      conversacionesForm.agregarMensaje(remitente, texto, timestamp);
    }
  }

  public void onHistorialRecibido(String otherUser, java.util.List<ConversacionesForm.MensajeChat> mensajes) {
    if (conversacionesForm != null && conversacionesForm.isVisible()) {
      conversacionesForm.recibirHistorial(otherUser, mensajes);
    }
  }

  public ConversacionesForm getConversacionesForm() {
    return conversacionesForm;
  }

  public ContactosForm getContactosForm() {
    return contactosForm;
  }

  public void setContactosForm(ContactosForm form) {
    this.contactosForm = form;
  }

  public E2ESession getE2ESession() {
    return e2eSession;
  }
}
