package Cliente;

import Protocolo.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.List;

public class ConversacionesForm extends JFrame {
  private ChatClient client;
  private E2ESession e2eSession;
  private String currentChatUser;
  
  // Panel izquierdo: Lista de conversaciones
  private JList<ConversacionItem> listaConversaciones;
  private DefaultListModel<ConversacionItem> modeloConversaciones;
  
  // Panel derecho: Chat individual
  private JTextPane areaChat;
  private JTextField campoMensaje;
  private JLabel lblDestinatario;
  private JButton btnEnviar;
  private JButton btnHistorial;
  
  private Map<String, List<MensajeChat>> mensajesPorUsuario;
  private SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm:ss");
  private SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy");

  public ConversacionesForm(ChatClient client, E2ESession e2eSession) {
    this.client = client;
    this.e2eSession = e2eSession;
    this.mensajesPorUsuario = new HashMap<>();
    setTitle("Chat - " + (client.getUsername() != null ? client.getUsername() : "Usuario"));
    setSize(900, 600);
    setLocationRelativeTo(null);
    setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
    initialize();
    crearMenu();
    
    // Cargar contactos para mostrar conversaciones
    if (client != null && client.getUsername() != null) {
      Protocolo.WireMessage msg = Protocolo.WireMessage.of("LIST_CONTACTS");
      msg.from = client.getUsername();
      client.enviarMensaje(msg);
    }
  }

  public E2ESession getE2ESession() {
    return e2eSession;
  }
  
  /**
   * Envía mensajes pendientes a un destinatario después de completar el intercambio de claves
   */
  public void enviarMensajesPendientes(String destinatario) {
    System.out.println("ConversacionesForm.enviarMensajesPendientes para " + destinatario);
    if (destinatario == null || client == null || !e2eSession.tieneClaveCompartida(destinatario)) {
      System.out.println("No se pueden enviar mensajes pendientes: destinatario nulo, cliente nulo o no hay clave compartida");
      return;
    }
    
    // Buscar mensajes pendientes en la conversación
    List<MensajeChat> mensajes = mensajesPorUsuario.getOrDefault(destinatario, new ArrayList<>());
    List<MensajeChat> mensajesPendientes = new ArrayList<>();
    List<MensajeChat> mensajesActualizados = new ArrayList<>();
    
    for (MensajeChat msg : mensajes) {
      if (msg.getRemitente().equals(client.getUsername()) && msg.getTexto().contains("[pendiente de envío]")) {
        // Encontrado mensaje pendiente
        mensajesPendientes.add(msg);
        // Crear versión actualizada del mensaje (sin el marcador de pendiente)
        String textoOriginal = msg.getTexto().replace(" [pendiente de envío]", "");
        mensajesActualizados.add(new MensajeChat(msg.getRemitente(), textoOriginal, msg.getTimestamp()));
      } else {
        // Mantener mensaje original
        mensajesActualizados.add(msg);
      }
    }
    
    // Actualizar la lista de mensajes
    if (!mensajesPendientes.isEmpty()) {
      mensajesPorUsuario.put(destinatario, mensajesActualizados);
      System.out.println("Encontrados " + mensajesPendientes.size() + " mensajes pendientes para " + destinatario);
      
      // Enviar cada mensaje pendiente
      for (MensajeChat msg : mensajesPendientes) {
        try {
          String textoOriginal = msg.getTexto().replace(" [pendiente de envío]", "");
          System.out.println("Enviando mensaje pendiente: " + textoOriginal);
          
          // Cifrar y enviar
          String ciphertext = e2eSession.cifrarMensaje(destinatario, textoOriginal);
          WireMessage wireMsg = WireMessage.of("DM");
          wireMsg.from = client.getUsername();
          wireMsg.to = destinatario;
          wireMsg.ts = System.currentTimeMillis();
          wireMsg.payload.put("ciphertext", ciphertext);
          client.enviarMensaje(wireMsg);
          
          System.out.println("Mensaje pendiente enviado correctamente");
        } catch (Exception e) {
          System.out.println("ERROR enviando mensaje pendiente: " + e.getMessage());
          e.printStackTrace();
        }
      }
      
      // Actualizar la vista si es la conversación actual
      if (destinatario.equals(currentChatUser)) {
        mostrarMensajesGuardados(destinatario);
      }
    } else {
      System.out.println("No hay mensajes pendientes para " + destinatario);
    }
  }

  private void initialize() {
    setLayout(new BorderLayout());

    // Panel principal dividido
    JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
    splitPane.setDividerLocation(300);
    splitPane.setResizeWeight(0.3);

    // Panel izquierdo: Lista de conversaciones
    JPanel panelIzquierdo = new JPanel(new BorderLayout());
    panelIzquierdo.setBorder(new EmptyBorder(10, 10, 10, 10));

    JLabel lblTitulo = new JLabel("Conversaciones");
    lblTitulo.setFont(new Font(lblTitulo.getFont().getName(), Font.BOLD, 14));
    panelIzquierdo.add(lblTitulo, BorderLayout.NORTH);

    modeloConversaciones = new DefaultListModel<>();
    listaConversaciones = new JList<>(modeloConversaciones);
    listaConversaciones.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
    listaConversaciones.setCellRenderer(new ConversacionListCellRenderer());
    listaConversaciones.addListSelectionListener(e -> {
      if (!e.getValueIsAdjusting()) {
        ConversacionItem selected = listaConversaciones.getSelectedValue();
        if (selected != null) {
          abrirConversacion(selected.getUsername());
        }
      }
    });

    JScrollPane scrollConversaciones = new JScrollPane(listaConversaciones);
    panelIzquierdo.add(scrollConversaciones, BorderLayout.CENTER);

    // Panel derecho: Chat individual
    JPanel panelDerecho = new JPanel(new BorderLayout());
    panelDerecho.setBorder(new EmptyBorder(10, 10, 10, 10));

    // Header del chat
    JPanel panelHeader = new JPanel(new BorderLayout());
    lblDestinatario = new JLabel("Selecciona una conversación");
    lblDestinatario.setFont(new Font(lblDestinatario.getFont().getName(), Font.BOLD, 14));
    panelHeader.add(lblDestinatario, BorderLayout.WEST);
    
    btnHistorial = new JButton("Historial");
    btnHistorial.addActionListener(e -> cargarHistorial());
    panelHeader.add(btnHistorial, BorderLayout.EAST);
    panelDerecho.add(panelHeader, BorderLayout.NORTH);

    // Área de chat
    areaChat = new JTextPane();
    areaChat.setEditable(false);
    areaChat.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
    JScrollPane scrollChat = new JScrollPane(areaChat);
    scrollChat.setBorder(new EmptyBorder(10, 0, 10, 0));
    panelDerecho.add(scrollChat, BorderLayout.CENTER);

    // Panel de envío
    JPanel panelEnvio = new JPanel(new BorderLayout());
    campoMensaje = new JTextField();
    campoMensaje.addActionListener(e -> enviarMensaje());
    btnEnviar = new JButton("Enviar");
    btnEnviar.addActionListener(e -> enviarMensaje());
    btnEnviar.setEnabled(false);
    
    panelEnvio.add(campoMensaje, BorderLayout.CENTER);
    panelEnvio.add(btnEnviar, BorderLayout.EAST);
    panelDerecho.add(panelEnvio, BorderLayout.SOUTH);

    splitPane.setLeftComponent(panelIzquierdo);
    splitPane.setRightComponent(panelDerecho);

    add(splitPane, BorderLayout.CENTER);
  }

  private void crearMenu() {
    JMenuBar menuBar = new JMenuBar();
    
    JMenu menuOpciones = new JMenu("Opciones");
    JMenuItem itemContactos = new JMenuItem("Gestionar Contactos");
    JMenuItem itemDesconectar = new JMenuItem("Desconectar");
    
    itemContactos.addActionListener(e -> abrirContactos());
    itemDesconectar.addActionListener(e -> desconectar());
    
    menuOpciones.add(itemContactos);
    menuOpciones.addSeparator();
    menuOpciones.add(itemDesconectar);
    
    menuBar.add(menuOpciones);
    setJMenuBar(menuBar);
  }

  private void abrirContactos() {
    System.out.println("ConversacionesForm.abrirContactos()");
    // Crear el formulario de contactos
    ContactosForm contactosForm = new ContactosForm(client);
    contactosForm.setConversacionesForm(this);
    
    // Establecer la referencia en ClienteForm
    if (client != null && client.getForm() != null) {
      System.out.println("Estableciendo contactosForm en ClienteForm");
      client.getForm().setContactosForm(contactosForm);
    } else {
      System.out.println("ERROR: No se puede establecer contactosForm en ClienteForm (client o form es null)");
    }
    
    contactosForm.setVisible(true);
  }

  private void abrirConversacion(String username) {
    System.out.println("ConversacionesForm.abrirConversacion: " + username);
    currentChatUser = username;
    lblDestinatario.setText("Chat con: " + username);
    btnEnviar.setEnabled(true);
    campoMensaje.setEnabled(true);
    
    // Iniciar intercambio de claves si no hay clave compartida
    try {
      // No iniciar intercambio de claves con "Sistema" o si el usuario es el mismo que el cliente
      if (!username.equals("Sistema") && !username.equals(client.getUsername()) && !e2eSession.tieneClaveCompartida(username)) {
        System.out.println("No hay clave compartida con " + username + ", iniciando intercambio automático");
        String publicKey = e2eSession.getPublicKeyBase64();
        WireMessage keyOffer = WireMessage.of("KEY_OFFER");
        keyOffer.from = client.getUsername();
        keyOffer.to = username;
        keyOffer.payload.put("publicKey", publicKey);
        client.enviarMensaje(keyOffer);
        
        // Agregar mensaje de sistema a la conversación actual
        mensajesPorUsuario.putIfAbsent(username, new ArrayList<>());
        mensajesPorUsuario.get(username).add(new MensajeChat("Sistema", "Iniciando intercambio de claves con " + username + "...", System.currentTimeMillis()));
      } else if (username.equals("Sistema")) {
        System.out.println("No se inicia intercambio de claves con 'Sistema'");
      } else if (username.equals(client.getUsername())) {
        System.out.println("No se inicia intercambio de claves con uno mismo");
      } else {
        System.out.println("Ya existe clave compartida con " + username);
      }
    } catch (Exception e) {
      System.out.println("ERROR al iniciar intercambio de claves: " + e.getMessage());
      e.printStackTrace();
    }
    
    // Mostrar mensajes guardados
    mostrarMensajesGuardados(username);
  }

  public void abrirConversacionDesdeContacto(String username) {
    System.out.println("ConversacionesForm.abrirConversacionDesdeContacto: " + username);
    
    // Asegurarse de que existe en la lista de mensajes
    mensajesPorUsuario.putIfAbsent(username, new ArrayList<>());
    System.out.println("Lista de mensajes inicializada para: " + username);
    
    // Seleccionar en la lista de conversaciones
    boolean encontrado = false;
    for (int i = 0; i < modeloConversaciones.getSize(); i++) {
      ConversacionItem item = modeloConversaciones.getElementAt(i);
      if (item.getUsername().equals(username)) {
        System.out.println("Contacto encontrado en la lista, seleccionando índice: " + i);
        listaConversaciones.setSelectedIndex(i);
        encontrado = true;
        break;
      }
    }
    
    // Si no está en la lista, agregarlo
    if (!encontrado) {
      System.out.println("Contacto no encontrado en la lista, agregando nuevo item");
      modeloConversaciones.addElement(new ConversacionItem(username, "Nueva conversación", System.currentTimeMillis()));
      listaConversaciones.setSelectedIndex(modeloConversaciones.getSize() - 1);
    }
    
    // Cargar historial si existe
    System.out.println("Cargando historial para: " + username);
    cargarHistorial(username);
    
    // Abrir la conversación
    System.out.println("Abriendo conversación con: " + username);
    abrirConversacion(username);
  }
  
  private void cargarHistorial(String username) {
    if (client != null && username != null) {
      System.out.println("Solicitando historial para: " + username);
      WireMessage msg = WireMessage.of("GET_HISTORY");
      msg.from = client.getUsername();
      msg.payload.put("otherUser", username);
      msg.payload.put("limit", "100");
      client.enviarMensaje(msg);
    }
  }

  private void mostrarMensajesGuardados(String username) {
    SwingUtilities.invokeLater(() -> {
      areaChat.setText("");
      List<MensajeChat> mensajes = mensajesPorUsuario.getOrDefault(username, new ArrayList<>());
      
      // Ordenar por timestamp
      mensajes.sort(Comparator.comparingLong(MensajeChat::getTimestamp));
      
      StringBuilder sb = new StringBuilder();
      for (MensajeChat msg : mensajes) {
        String hora = timeFormat.format(new Date(msg.getTimestamp()));
        sb.append(hora).append(" ").append(msg.getRemitente()).append(": ").append(msg.getTexto()).append("\n");
      }
      
      areaChat.setText(sb.toString());
      // Scroll al final
      areaChat.setCaretPosition(areaChat.getDocument().getLength());
    });
  }

  public void agregarMensaje(String remitente, String texto, long timestamp) {
    System.out.println("ConversacionesForm.agregarMensaje de " + remitente + ": " + texto);
    if (remitente == null || client == null) {
      System.out.println("Error: remitente o client es null");
      return;
    }
    
    // Manejo especial para mensajes del sistema
    if (remitente.equals("Sistema")) {
      System.out.println("Mensaje del sistema recibido, mostrando en conversación actual");
      // Mostrar en la conversación actual sin cambiar de usuario
      if (currentChatUser != null) {
        mensajesPorUsuario.putIfAbsent(currentChatUser, new ArrayList<>());
        mensajesPorUsuario.get(currentChatUser).add(new MensajeChat(remitente, texto, timestamp));
        mostrarMensajesGuardados(currentChatUser);
      } else {
        System.out.println("No hay conversación actual, no se puede mostrar mensaje del sistema");
      }
      return;
    }
    
    // Si es un mensaje directo, determinar el otro usuario
    String otroUsuario = null;
    if (remitente.equals(client.getUsername())) {
      // Mensaje enviado por mí, usar el destinatario actual
      otroUsuario = currentChatUser;
      System.out.println("Mensaje enviado por mí, destinatario: " + otroUsuario);
    } else {
      otroUsuario = remitente;
      System.out.println("Mensaje recibido de: " + otroUsuario);
    }
    
    if (otroUsuario != null) {
      System.out.println("Guardando mensaje en conversación con: " + otroUsuario);
      mensajesPorUsuario.putIfAbsent(otroUsuario, new ArrayList<>());
      mensajesPorUsuario.get(otroUsuario).add(new MensajeChat(remitente, texto, timestamp));
      
      // Si esta conversación está abierta, actualizar
      if (otroUsuario.equals(currentChatUser)) {
        System.out.println("Conversación actual, actualizando vista");
        mostrarMensajesGuardados(otroUsuario);
      } else {
        System.out.println("Conversación no actual, no se actualiza la vista");
      }
      
      // Actualizar lista de conversaciones
      actualizarListaConversaciones();
    } else {
      System.out.println("Error: No se pudo determinar el otro usuario");
    }
  }
  
  public void agregarMensajeEnviado(String destinatario, String texto, long timestamp) {
    if (destinatario == null || client == null) return;
    mensajesPorUsuario.putIfAbsent(destinatario, new ArrayList<>());
    mensajesPorUsuario.get(destinatario).add(new MensajeChat(client.getUsername(), texto, timestamp));
    
    if (destinatario.equals(currentChatUser)) {
      mostrarMensajesGuardados(destinatario);
    }
    
    actualizarListaConversaciones();
  }

  public void actualizarListaConversaciones() {
    SwingUtilities.invokeLater(() -> {
      // Obtener todos los usuarios con los que hay conversación
      Set<String> usuarios = new HashSet<>(mensajesPorUsuario.keySet());
      
      // Limpiar y agregar
      modeloConversaciones.clear();
      for (String usuario : usuarios) {
        List<MensajeChat> mensajes = mensajesPorUsuario.get(usuario);
        if (!mensajes.isEmpty()) {
          MensajeChat ultimo = mensajes.get(mensajes.size() - 1);
          modeloConversaciones.addElement(new ConversacionItem(usuario, ultimo.getTexto(), ultimo.getTimestamp()));
        }
      }
      
      // Ordenar por último mensaje
      List<ConversacionItem> items = new ArrayList<>();
      for (int i = 0; i < modeloConversaciones.getSize(); i++) {
        items.add(modeloConversaciones.getElementAt(i));
      }
      items.sort((a, b) -> Long.compare(b.getTimestamp(), a.getTimestamp()));
      
      modeloConversaciones.clear();
      for (ConversacionItem item : items) {
        modeloConversaciones.addElement(item);
      }
    });
  }

  private void enviarMensaje() {
    System.out.println("ConversacionesForm.enviarMensaje()");
    if (currentChatUser == null || client == null) {
      System.out.println("Error: No hay chat seleccionado o cliente no conectado");
      JOptionPane.showMessageDialog(this, "Selecciona una conversación primero", "Aviso", JOptionPane.INFORMATION_MESSAGE);
      return;
    }

    // No enviar mensajes a "Sistema"
    if (currentChatUser.equals("Sistema")) {
      System.out.println("No se pueden enviar mensajes a 'Sistema'");
      JOptionPane.showMessageDialog(this, "No se pueden enviar mensajes a Sistema", "Aviso", JOptionPane.INFORMATION_MESSAGE);
      return;
    }

    System.out.println("Enviando mensaje a: " + currentChatUser);
    String texto = campoMensaje.getText().trim();
    if (texto.isEmpty()) {
      System.out.println("Mensaje vacío, no se envía");
      return;
    }

    try {
      // Si no hay clave compartida, iniciar key exchange y guardar el mensaje para enviarlo después
      if (!e2eSession.tieneClaveCompartida(currentChatUser)) {
        System.out.println("No hay clave compartida con " + currentChatUser + ", iniciando intercambio");
        
        // Guardar el mensaje pendiente para enviarlo después del intercambio
        mensajesPorUsuario.putIfAbsent(currentChatUser, new ArrayList<>());
        mensajesPorUsuario.get(currentChatUser).add(new MensajeChat(client.getUsername(), texto + " [pendiente de envío]", System.currentTimeMillis()));
        mostrarMensajesGuardados(currentChatUser);
        
        // Iniciar intercambio de claves
        String publicKey = e2eSession.getPublicKeyBase64();
        WireMessage keyOffer = WireMessage.of("KEY_OFFER");
        keyOffer.from = client.getUsername();
        keyOffer.to = currentChatUser;
        keyOffer.payload.put("publicKey", publicKey);
        System.out.println("Enviando KEY_OFFER a " + currentChatUser);
        client.enviarMensaje(keyOffer);
        
        // Agregar mensaje de sistema
        mensajesPorUsuario.get(currentChatUser).add(new MensajeChat("Sistema", "Iniciando intercambio de claves con " + currentChatUser + "...", System.currentTimeMillis()));
        mostrarMensajesGuardados(currentChatUser);
        
        campoMensaje.setText("");
        JOptionPane.showMessageDialog(this, 
            "Iniciando intercambio de claves con " + currentChatUser + ".\n" +
            "El mensaje se enviará automáticamente cuando se complete el intercambio.", 
            "Intercambio de claves", JOptionPane.INFORMATION_MESSAGE);
        return;
      }

      System.out.println("Cifrando mensaje para " + currentChatUser);
      // Cifrar mensaje
      String ciphertext = e2eSession.cifrarMensaje(currentChatUser, texto);

      WireMessage msg = WireMessage.of("DM");
      msg.from = client.getUsername();
      msg.to = currentChatUser;
      msg.ts = System.currentTimeMillis();
      msg.payload.put("ciphertext", ciphertext);
      System.out.println("Enviando DM cifrado a " + currentChatUser);
      client.enviarMensaje(msg);

      // Agregar a la lista local
      System.out.println("Agregando mensaje enviado a la conversación local");
      agregarMensajeEnviado(currentChatUser, texto, System.currentTimeMillis());

      campoMensaje.setText("");
    } catch (Exception e) {
      System.out.println("ERROR enviando mensaje: " + e.getMessage());
      JOptionPane.showMessageDialog(this, "Error enviando mensaje: " + e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
      e.printStackTrace();
    }
  }

  private void cargarHistorial() {
    if (currentChatUser == null || client == null) {
      JOptionPane.showMessageDialog(this, "Selecciona una conversación primero", "Aviso", JOptionPane.INFORMATION_MESSAGE);
      return;
    }

    WireMessage msg = WireMessage.of("GET_HISTORY");
    msg.from = client.getUsername();
    msg.payload.put("otherUser", currentChatUser);
    msg.payload.put("limit", "100");
    client.enviarMensaje(msg);
  }

  public void recibirHistorial(String otherUser, List<MensajeChat> mensajes) {
    if (otherUser != null && mensajes != null) {
      mensajesPorUsuario.put(otherUser, mensajes);
      if (otherUser.equals(currentChatUser)) {
        mostrarMensajesGuardados(otherUser);
      }
      actualizarListaConversaciones();
    }
  }

  public void actualizarContactosParaConversaciones(String contactsStr) {
    // Cuando recibimos la lista de contactos, podemos crear conversaciones vacías
    // para que aparezcan en la lista aunque no haya mensajes aún
    if (contactsStr != null && !contactsStr.isEmpty()) {
      String[] parts = contactsStr.split(",");
      for (String part : parts) {
        if (!part.isEmpty()) {
          String[] userStatus = part.split(":");
          if (userStatus.length > 0) {
            String username = userStatus[0].trim();
            // Si no hay mensajes con este usuario, crear una entrada vacía
            if (!mensajesPorUsuario.containsKey(username)) {
              mensajesPorUsuario.put(username, new ArrayList<>());
            }
          }
        }
      }
      actualizarListaConversaciones();
    }
  }

  private void desconectar() {
    int confirm = JOptionPane.showConfirmDialog(this, 
        "¿Desconectarte del servidor?", 
        "Confirmar", 
        JOptionPane.YES_NO_OPTION);
    if (confirm == JOptionPane.YES_OPTION) {
      if (client != null) {
        client.desconectar();
      }
      System.exit(0);
    }
  }

  // Clases internas para modelar datos
  public static class ConversacionItem {
    private String username;
    private String ultimoMensaje;
    private long timestamp;

    public ConversacionItem(String username, String ultimoMensaje, long timestamp) {
      this.username = username;
      this.ultimoMensaje = ultimoMensaje;
      this.timestamp = timestamp;
    }

    public String getUsername() { return username; }
    public String getUltimoMensaje() { return ultimoMensaje; }
    public long getTimestamp() { return timestamp; }

    @Override
    public String toString() {
      SimpleDateFormat sdf = new SimpleDateFormat("HH:mm");
      String hora = sdf.format(new Date(timestamp));
      String preview = ultimoMensaje.length() > 30 ? ultimoMensaje.substring(0, 30) + "..." : ultimoMensaje;
      return username + "\n" + preview + " - " + hora;
    }
  }

  public static class MensajeChat {
    private String remitente;
    private String texto;
    private long timestamp;

    public MensajeChat(String remitente, String texto, long timestamp) {
      this.remitente = remitente;
      this.texto = texto;
      this.timestamp = timestamp;
    }

    public String getRemitente() { return remitente; }
    public String getTexto() { return texto; }
    public long getTimestamp() { return timestamp; }
  }

  // Renderer personalizado para la lista de conversaciones
  private class ConversacionListCellRenderer extends DefaultListCellRenderer {
    @Override
    public Component getListCellRendererComponent(JList<?> list, Object value, int index,
        boolean isSelected, boolean cellHasFocus) {
      super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
      
      if (value instanceof ConversacionItem) {
        ConversacionItem item = (ConversacionItem) value;
        setText(item.toString());
        setFont(new Font(getFont().getName(), Font.PLAIN, 12));
      }
      
      return this;
    }
  }
}
