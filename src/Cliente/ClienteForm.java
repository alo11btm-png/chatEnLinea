package Cliente;

import Protocolo.*;
import java.awt.EventQueue;
import javax.swing.JFrame;
import javax.swing.UIManager;
import javax.swing.JTextPane;
import javax.swing.JLabel;
import javax.swing.JTextField;
import javax.swing.JButton;
import javax.swing.JPasswordField;
import javax.swing.JList;
import javax.swing.JScrollPane;
import javax.swing.DefaultListModel;


public class ClienteForm {
  private ChatClient client;
  private JFrame frmClienteChat;
  private JTextField txServidor;
  private JTextField txMensaje;
  private JTextField txUsername;
  private JPasswordField txPassword;
  private JTextField txDestinatario;
  private JTextPane textPane;
  private JList<String> listaContactos;
  private DefaultListModel<String> modeloContactos;
  private boolean loggedIn = false;
  private E2ESession e2eSession;

  public static void main(String[] args) {
    EventQueue.invokeLater(new Runnable() {
      public void run() {
        try {
          ClienteForm window = new ClienteForm();
          window.frmClienteChat.setVisible(true);
        } catch (Exception e) {
          e.printStackTrace();
        }
      }
    });
  }

  public ClienteForm() {
    try {
      UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
      e2eSession = new E2ESession();
    } catch (Exception e) {
      e.printStackTrace();
    }
    initialize();
  }

  private void initialize() {
    frmClienteChat = new JFrame();
    frmClienteChat.setTitle("Chat Client - E2E Encrypted");
    frmClienteChat.setBounds(100, 100, 800, 600);
    frmClienteChat.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
    frmClienteChat.getContentPane().setLayout(null);

    // Panel de login
    JLabel lblServidor = new JLabel("Servidor:");
    lblServidor.setBounds(20, 20, 60, 20);
    frmClienteChat.getContentPane().add(lblServidor);

    txServidor = new JTextField("localhost");
    txServidor.setBounds(85, 20, 100, 20);
    frmClienteChat.getContentPane().add(txServidor);

    JLabel lblUsername = new JLabel("Usuario:");
    lblUsername.setBounds(200, 20, 60, 20);
    frmClienteChat.getContentPane().add(lblUsername);

    txUsername = new JTextField();
    txUsername.setBounds(265, 20, 120, 20);
    frmClienteChat.getContentPane().add(txUsername);

    JLabel lblPassword = new JLabel("Password:");
    lblPassword.setBounds(400, 20, 60, 20);
    frmClienteChat.getContentPane().add(lblPassword);

    txPassword = new JPasswordField();
    txPassword.setBounds(465, 20, 100, 20);
    frmClienteChat.getContentPane().add(txPassword);

    JButton btnRegistrar = new JButton("Registrar");
    btnRegistrar.setBounds(580, 18, 80, 25);
    btnRegistrar.addActionListener(e -> registrar());
    frmClienteChat.getContentPane().add(btnRegistrar);

    JButton btnLogin = new JButton("Login");
    btnLogin.setBounds(670, 18, 80, 25);
    btnLogin.addActionListener(e -> login());
    frmClienteChat.getContentPane().add(btnLogin);

    // Lista de contactos
    JLabel lblContactos = new JLabel("Contactos:");
    lblContactos.setBounds(20, 60, 100, 20);
    frmClienteChat.getContentPane().add(lblContactos);

    modeloContactos = new DefaultListModel<>();
    listaContactos = new JList<>(modeloContactos);
    JScrollPane scrollContactos = new JScrollPane(listaContactos);
    scrollContactos.setBounds(20, 85, 180, 200);
    frmClienteChat.getContentPane().add(scrollContactos);

    JButton btnAgregarContacto = new JButton("Agregar");
    btnAgregarContacto.setBounds(20, 295, 85, 25);
    btnAgregarContacto.addActionListener(e -> agregarContacto());
    frmClienteChat.getContentPane().add(btnAgregarContacto);

    JButton btnEliminarContacto = new JButton("Eliminar");
    btnEliminarContacto.setBounds(115, 295, 85, 25);
    btnEliminarContacto.addActionListener(e -> eliminarContacto());
    frmClienteChat.getContentPane().add(btnEliminarContacto);

    // Área de chat
    JScrollPane scrollPane = new JScrollPane();
    scrollPane.setBounds(220, 60, 530, 380);
    frmClienteChat.getContentPane().add(scrollPane);

    textPane = new JTextPane();
    scrollPane.setViewportView(textPane);
    textPane.setEditable(false);

    // Destinatario y mensaje
    JLabel lblDestinatario = new JLabel("Para:");
    lblDestinatario.setBounds(220, 450, 40, 20);
    frmClienteChat.getContentPane().add(lblDestinatario);

    txDestinatario = new JTextField();
    txDestinatario.setBounds(265, 450, 150, 20);
    frmClienteChat.getContentPane().add(txDestinatario);

    txMensaje = new JTextField();
    txMensaje.setBounds(220, 480, 400, 25);
    txMensaje.addActionListener(e -> enviarMensaje());
    frmClienteChat.getContentPane().add(txMensaje);

    JButton btnEnviar = new JButton("Enviar");
    btnEnviar.setBounds(630, 478, 80, 30);
    btnEnviar.addActionListener(e -> enviarMensaje());
    frmClienteChat.getContentPane().add(btnEnviar);

    JButton btnDesconectar = new JButton("Desconectar");
    btnDesconectar.setBounds(720, 478, 100, 30);
    btnDesconectar.addActionListener(e -> desconectar());
    frmClienteChat.getContentPane().add(btnDesconectar);
  }

  private void registrar() {
    if (client == null) {
      conectar();
    }
    if (client == null) return;

    String username = txUsername.getText();
    String password = new String(txPassword.getPassword());
    if (username.isEmpty() || password.isEmpty()) {
      textPane.setText(textPane.getText() + "\n✗ Usuario y password requeridos");
      return;
    }

    WireMessage msg = WireMessage.of("REGISTER");
    msg.payload.put("username", username);
    msg.payload.put("password", password);
    msg.payload.put("displayName", username);
    client.enviarMensaje(msg);
  }

  private void login() {
    if (client == null) {
      conectar();
    }
    if (client == null) return;

    String username = txUsername.getText();
    String password = new String(txPassword.getPassword());
    if (username.isEmpty() || password.isEmpty()) {
      textPane.setText(textPane.getText() + "\n✗ Usuario y password requeridos");
      return;
    }

    WireMessage msg = WireMessage.of("LOGIN");
    msg.payload.put("username", username);
    msg.payload.put("password", password);
    client.enviarMensaje(msg);
  }

  private void conectar() {
    try {
      String host = txServidor.getText().isEmpty() ? "localhost" : txServidor.getText();
      client = new ChatClient(host, 1234, textPane);
      client.setForm(this);
      textPane.setText("Conectando a " + host + ":1234...");
    } catch (Exception e) {
      textPane.setText(textPane.getText() + "\n✗ Error conectando: " + e.getMessage());
    }
  }

  private void agregarContacto() {
    if (!loggedIn || client == null) {
      textPane.setText(textPane.getText() + "\n✗ Debes estar logueado");
      return;
    }

    String contactUsername = javax.swing.JOptionPane.showInputDialog("Nombre de usuario del contacto:");
    if (contactUsername == null || contactUsername.isEmpty()) return;

    WireMessage msg = WireMessage.of("ADD_CONTACT");
    msg.from = client.getUsername();
    msg.payload.put("contactUsername", contactUsername);
    client.enviarMensaje(msg);

    // Refrescar lista
    WireMessage listMsg = WireMessage.of("LIST_CONTACTS");
    msg.from = client.getUsername();
    client.enviarMensaje(listMsg);
  }

  private void eliminarContacto() {
    if (!loggedIn || client == null) return;

    String selected = listaContactos.getSelectedValue();
    if (selected == null) return;

    String contactUsername = selected.split(" ")[0]; // Asume formato "username STATUS"

    WireMessage msg = WireMessage.of("REMOVE_CONTACT");
    msg.from = client.getUsername();
    msg.payload.put("contactUsername", contactUsername);
    client.enviarMensaje(msg);

    // Refrescar lista
    WireMessage listMsg = WireMessage.of("LIST_CONTACTS");
    msg.from = client.getUsername();
    client.enviarMensaje(listMsg);
  }

  private void enviarMensaje() {
    if (!loggedIn || client == null) {
      textPane.setText(textPane.getText() + "\n✗ Debes estar logueado");
      return;
    }

    String texto = txMensaje.getText();
    String destinatario = txDestinatario.getText();
    if (texto.isEmpty() || destinatario.isEmpty()) {
      textPane.setText(textPane.getText() + "\n✗ Destinatario y mensaje requeridos");
      return;
    }

    try {
      // Si no hay clave compartida, iniciar key exchange
      if (!e2eSession.tieneClaveCompartida(destinatario)) {
        String publicKey = e2eSession.getPublicKeyBase64();
        WireMessage keyOffer = WireMessage.of("KEY_OFFER");
        keyOffer.from = client.getUsername();
        keyOffer.to = destinatario;
        keyOffer.payload.put("publicKey", publicKey);
        client.enviarMensaje(keyOffer);
        textPane.setText(textPane.getText() + "\n[Iniciando intercambio de claves con " + destinatario + "...]");
        // Esperar KEY_ANSWER antes de enviar el mensaje
        // Por simplicidad, guardamos el mensaje pendiente o mostramos un error
        textPane.setText(textPane.getText() + "\n✗ Espera a que se complete el intercambio de claves");
        return;
      }

      // Cifrar mensaje
      String ciphertext = e2eSession.cifrarMensaje(destinatario, texto);

      WireMessage msg = WireMessage.of("DM");
      msg.from = client.getUsername();
      msg.to = destinatario;
      msg.ts = System.currentTimeMillis();
      msg.payload.put("ciphertext", ciphertext);
      client.enviarMensaje(msg);

      // Mostrar en el chat local
      java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("HH:mm:ss");
      textPane.setText(textPane.getText() + "\n" + sdf.format(new java.util.Date()) + " " + client.getUsername() + ": " + texto);

      txMensaje.setText("");
    } catch (Exception e) {
      textPane.setText(textPane.getText() + "\n✗ Error cifrando/enviando: " + e.getMessage());
      e.printStackTrace();
    }
  }

  private void desconectar() {
    if (client != null) {
      client.desconectar();
      client = null;
      loggedIn = false;
      modeloContactos.clear();
      textPane.setText(textPane.getText() + "\n\nDesconectado.");
    }
  }

  // Método público para actualizar el estado de login
  public void setLoggedIn(boolean loggedIn) {
    this.loggedIn = loggedIn;
    if (loggedIn) {
      // Refrescar contactos al loguearse
      WireMessage msg = WireMessage.of("LIST_CONTACTS");
      msg.from = client.getUsername();
      client.enviarMensaje(msg);
    }
  }

  public void actualizarContactos(String contactsStr) {
    modeloContactos.clear();
    if (contactsStr != null && !contactsStr.isEmpty()) {
      String[] parts = contactsStr.split(",");
      for (String part : parts) {
        if (!part.isEmpty()) {
          modeloContactos.addElement(part);
        }
      }
    }
  }

  public E2ESession getE2ESession() {
    return e2eSession;
  }
}
