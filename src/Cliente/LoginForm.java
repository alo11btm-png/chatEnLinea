package Cliente;

import Protocolo.*;
import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

public class LoginForm extends JDialog {
  private ChatClient client;
  private JTextField txServidor;
  private JTextField txUsername;
  private JPasswordField txPassword;
  private JLabel lblStatus;
  private boolean loginExitoso = false;
  private String username;
  private long userId;
  private E2ESession e2eSession;
  private ClienteForm clienteForm;

  public LoginForm(JFrame parent) {
    super(parent, "Iniciar Sesión / Registro", true);
    try {
      e2eSession = new E2ESession();
    } catch (Exception e) {
      e.printStackTrace();
    }
    initialize();
  }

  public void setClienteForm(ClienteForm clienteForm) {
    this.clienteForm = clienteForm;
    if (client != null && clienteForm != null) {
      client.setForm(clienteForm);
    }
  }

  private void initialize() {
    setSize(400, 300);
    setLocationRelativeTo(null);
    setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
    getContentPane().setLayout(new BorderLayout());

    // Panel principal
    JPanel panel = new JPanel(new GridBagLayout());
    GridBagConstraints gbc = new GridBagConstraints();
    gbc.insets = new Insets(5, 5, 5, 5);
    gbc.anchor = GridBagConstraints.WEST;

    // Servidor
    gbc.gridx = 0;
    gbc.gridy = 0;
    panel.add(new JLabel("Servidor:"), gbc);
    gbc.gridx = 1;
    gbc.fill = GridBagConstraints.HORIZONTAL;
    gbc.weightx = 1.0;
    txServidor = new JTextField("localhost", 15);
    panel.add(txServidor, gbc);

    // Usuario
    gbc.gridx = 0;
    gbc.gridy = 1;
    gbc.fill = GridBagConstraints.NONE;
    gbc.weightx = 0;
    panel.add(new JLabel("Usuario:"), gbc);
    gbc.gridx = 1;
    gbc.fill = GridBagConstraints.HORIZONTAL;
    gbc.weightx = 1.0;
    txUsername = new JTextField(15);
    panel.add(txUsername, gbc);

    // Password
    gbc.gridx = 0;
    gbc.gridy = 2;
    gbc.fill = GridBagConstraints.NONE;
    gbc.weightx = 0;
    panel.add(new JLabel("Contraseña:"), gbc);
    gbc.gridx = 1;
    gbc.fill = GridBagConstraints.HORIZONTAL;
    gbc.weightx = 1.0;
    txPassword = new JPasswordField(15);
    panel.add(txPassword, gbc);

    // Status
    gbc.gridx = 0;
    gbc.gridy = 3;
    gbc.gridwidth = 2;
    gbc.fill = GridBagConstraints.HORIZONTAL;
    lblStatus = new JLabel(" ");
    lblStatus.setForeground(Color.RED);
    panel.add(lblStatus, gbc);

    // Botones
    JPanel btnPanel = new JPanel(new FlowLayout());
    JButton btnRegistrar = new JButton("Registrar");
    JButton btnLogin = new JButton("Iniciar Sesión");
    JButton btnCancelar = new JButton("Cancelar");

    btnRegistrar.addActionListener(e -> registrar());
    btnLogin.addActionListener(e -> login());
    btnCancelar.addActionListener(e -> {
      loginExitoso = false;
      dispose();
    });

    btnPanel.add(btnRegistrar);
    btnPanel.add(btnLogin);
    btnPanel.add(btnCancelar);

    gbc.gridx = 0;
    gbc.gridy = 4;
    gbc.gridwidth = 2;
    panel.add(btnPanel, gbc);

    getContentPane().add(panel, BorderLayout.CENTER);

    // Enter en password también hace login
    txPassword.addActionListener(e -> login());
    txUsername.addActionListener(e -> txPassword.requestFocus());
  }

  private void conectar() {
    if (client != null) return;
    try {
      String host = txServidor.getText().isEmpty() ? "localhost" : txServidor.getText();
      lblStatus.setText("Conectando a " + host + ":1234...");
      lblStatus.setForeground(Color.BLUE);
      client = new ChatClient(host, 1234);
      
      // Configurar inmediatamente la referencia al formulario principal
      if (clienteForm != null) {
        System.out.println("Configurando cliente con ClienteForm en conectar()");
        client.setForm(clienteForm);
      } else {
        System.out.println("ADVERTENCIA: clienteForm es null en conectar()");
      }
    } catch (Exception e) {
      lblStatus.setText("✗ Error conectando: " + e.getMessage());
      lblStatus.setForeground(Color.RED);
      client = null;
    }
  }

  private void registrar() {
    if (client == null) {
      conectar();
    }
    if (client == null) {
      lblStatus.setText("✗ No se pudo conectar al servidor");
      lblStatus.setForeground(Color.RED);
      return;
    }
    
    // Asegurarse de que el cliente tenga la referencia al formulario principal
    if (clienteForm != null && client != null) {
      System.out.println("Configurando cliente con ClienteForm en registrar()");
      client.setForm(clienteForm);
    } else {
      System.out.println("ADVERTENCIA: clienteForm o client es null en registrar()");
    }

    String username = txUsername.getText().trim();
    String password = new String(txPassword.getPassword());
    if (username.isEmpty() || password.isEmpty()) {
      lblStatus.setText("✗ Usuario y contraseña requeridos");
      lblStatus.setForeground(Color.RED);
      return;
    }

    lblStatus.setText("Registrando...");
    lblStatus.setForeground(Color.BLUE);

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
    if (client == null) {
      lblStatus.setText("✗ No se pudo conectar al servidor");
      lblStatus.setForeground(Color.RED);
      return;
    }
    
    // Asegurarse de que el cliente tenga la referencia al formulario principal
    if (clienteForm != null && client != null) {
      System.out.println("Configurando cliente con ClienteForm en login()");
      client.setForm(clienteForm);
    } else {
      System.out.println("ADVERTENCIA: clienteForm o client es null en login()");
    }

    String username = txUsername.getText().trim();
    String password = new String(txPassword.getPassword());
    if (username.isEmpty() || password.isEmpty()) {
      lblStatus.setText("✗ Usuario y contraseña requeridos");
      lblStatus.setForeground(Color.RED);
      return;
    }

    lblStatus.setText("Iniciando sesión...");
    lblStatus.setForeground(Color.BLUE);

    WireMessage msg = WireMessage.of("LOGIN");
    msg.payload.put("username", username);
    msg.payload.put("password", password);
    client.enviarMensaje(msg);
  }

  public void onRegisterSuccess() {
    SwingUtilities.invokeLater(() -> {
      lblStatus.setText("✓ Registro exitoso. Ahora puedes iniciar sesión.");
      lblStatus.setForeground(Color.GREEN);
    });
  }

  public void onLoginSuccess(String username, long userId) {
    SwingUtilities.invokeLater(() -> {
      System.out.println("LoginForm.onLoginSuccess para: " + username);
      this.username = username;
      this.userId = userId;
      this.loginExitoso = true;
      if (clienteForm != null && client != null) {
        System.out.println("Llamando a clienteForm.onLoginSuccess desde LoginForm");
        clienteForm.onLoginSuccess(username, userId, client);
      } else {
        System.out.println("ERROR: clienteForm es null o client es null en LoginForm.onLoginSuccess");
        if (clienteForm == null) {
          System.out.println("clienteForm es null");
        }
        if (client == null) {
          System.out.println("client es null");
        }
      }
      dispose();
    });
  }

  public void onError(String error) {
    SwingUtilities.invokeLater(() -> {
      lblStatus.setText("✗ " + error);
      lblStatus.setForeground(Color.RED);
    });
  }

  public boolean isLoginExitoso() {
    return loginExitoso;
  }

  public String getUsername() {
    return username;
  }

  public long getUserId() {
    return userId;
  }

  public ChatClient getClient() {
    return client;
  }

  public E2ESession getE2ESession() {
    return e2eSession;
  }
}
