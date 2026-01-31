package Cliente;

import Protocolo.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

public class ContactosForm extends JFrame {
  private ChatClient client;
  private JList<String> listaContactos;
  private DefaultListModel<String> modeloContactos;
  private JLabel lblEstado;
  private ConversacionesForm conversacionesForm;

  public ContactosForm(ChatClient client) {
    System.out.println("Creando ContactosForm");
    this.client = client;
    setTitle("Gestión de Contactos");
    setSize(400, 500);
    setLocationRelativeTo(null);
    setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
    
    // Auto-registrarse en ClienteForm si es posible
    if (client != null && client.getForm() != null) {
      System.out.println("Auto-registrando ContactosForm en ClienteForm");
      client.getForm().setContactosForm(this);
    } else {
      System.out.println("No se pudo auto-registrar ContactosForm (client o form es null)");
    }
    
    initialize();
    cargarContactos();
  }

  public void setConversacionesForm(ConversacionesForm conversacionesForm) {
    this.conversacionesForm = conversacionesForm;
  }
  
  @Override
  public void dispose() {
    System.out.println("ContactosForm.dispose()");
    // Desregistrarse de ClienteForm
    if (client != null && client.getForm() != null) {
      System.out.println("Desregistrando ContactosForm de ClienteForm");
      client.getForm().setContactosForm(null);
    }
    super.dispose();
  }

  private void initialize() {
    setLayout(new BorderLayout());

    // Panel superior
    JPanel panelSuperior = new JPanel(new BorderLayout());
    panelSuperior.setBorder(new EmptyBorder(10, 10, 10, 10));
    
    JLabel lblTitulo = new JLabel("Mis Contactos");
    lblTitulo.setFont(new Font(lblTitulo.getFont().getName(), Font.BOLD, 16));
    panelSuperior.add(lblTitulo, BorderLayout.WEST);

    lblEstado = new JLabel(" ");
    lblEstado.setForeground(Color.GRAY);
    panelSuperior.add(lblEstado, BorderLayout.EAST);

    // Lista de contactos
    modeloContactos = new DefaultListModel<>();
    listaContactos = new JList<>(modeloContactos);
    listaContactos.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
    listaContactos.setCellRenderer(new ContactoListCellRenderer());
    
    JScrollPane scrollContactos = new JScrollPane(listaContactos);
    scrollContactos.setBorder(new EmptyBorder(10, 10, 10, 10));

    // Doble clic en contacto abre conversación
    listaContactos.addMouseListener(new java.awt.event.MouseAdapter() {
      public void mouseClicked(java.awt.event.MouseEvent evt) {
        if (evt.getClickCount() == 2) {
          String selected = listaContactos.getSelectedValue();
          if (selected != null && conversacionesForm != null) {
            String contactUsername = selected.split(":")[0].trim();
            conversacionesForm.abrirConversacionDesdeContacto(contactUsername);
            dispose();
          }
        }
      }
    });

    // Panel de botones
    JPanel panelBotones = new JPanel(new FlowLayout());
    JButton btnAgregar = new JButton("Agregar Contacto");
    JButton btnEliminar = new JButton("Eliminar Contacto");
    JButton btnAbrirChat = new JButton("Abrir Chat");
    JButton btnActualizar = new JButton("Actualizar");
    JButton btnCerrar = new JButton("Cerrar");

    btnAgregar.addActionListener(e -> agregarContacto());
    btnEliminar.addActionListener(e -> eliminarContacto());
    btnAbrirChat.addActionListener(e -> {
      String selected = listaContactos.getSelectedValue();
      if (selected != null && conversacionesForm != null) {
        String contactUsername = selected.split(":")[0].trim();
        conversacionesForm.abrirConversacionDesdeContacto(contactUsername);
        dispose();
      } else if (selected == null) {
        JOptionPane.showMessageDialog(this, "Selecciona un contacto primero", "Aviso", JOptionPane.INFORMATION_MESSAGE);
      }
    });
    btnActualizar.addActionListener(e -> cargarContactos());
    btnCerrar.addActionListener(e -> dispose());

    panelBotones.add(btnAgregar);
    panelBotones.add(btnEliminar);
    panelBotones.add(btnAbrirChat);
    panelBotones.add(btnActualizar);
    panelBotones.add(btnCerrar);

    add(panelSuperior, BorderLayout.NORTH);
    add(scrollContactos, BorderLayout.CENTER);
    add(panelBotones, BorderLayout.SOUTH);
  }

  private void cargarContactos() {
    System.out.println("ContactosForm.cargarContactos()");
    if (client == null || client.getUsername() == null) {
      System.out.println("Error: cliente no conectado");
      lblEstado.setText("No conectado");
      return;
    }

    System.out.println("Solicitando lista de contactos para: " + client.getUsername());
    lblEstado.setText("Cargando...");
    WireMessage msg = WireMessage.of("LIST_CONTACTS");
    msg.from = client.getUsername();
    client.enviarMensaje(msg);
    System.out.println("Mensaje LIST_CONTACTS enviado");
  }

  private void agregarContacto() {
    System.out.println("ContactosForm.agregarContacto()");
    if (client == null || client.getUsername() == null) {
      System.out.println("Error: cliente no conectado");
      JOptionPane.showMessageDialog(this, "No estás conectado", "Error", JOptionPane.ERROR_MESSAGE);
      return;
    }

    String contactUsername = JOptionPane.showInputDialog(this, "Ingresa el nombre de usuario del contacto:", "Agregar Contacto", JOptionPane.QUESTION_MESSAGE);
    if (contactUsername == null || contactUsername.trim().isEmpty()) {
      System.out.println("Operación cancelada o nombre vacío");
      return;
    }

    contactUsername = contactUsername.trim();
    System.out.println("Agregando contacto: " + contactUsername);
    lblEstado.setText("Agregando contacto...");

    WireMessage msg = WireMessage.of("ADD_CONTACT");
    msg.from = client.getUsername();
    msg.payload.put("contactUsername", contactUsername);
    System.out.println("Enviando mensaje ADD_CONTACT desde " + client.getUsername() + " para " + contactUsername);
    client.enviarMensaje(msg);

    // Refrescar después de un momento
    System.out.println("Programando actualización de contactos en 1 segundo");
    Timer timer = new Timer(1000, e -> {
      System.out.println("Ejecutando actualización programada");
      cargarContactos();
    });
    timer.setRepeats(false);
    timer.start();
  }

  private void eliminarContacto() {
    if (client == null || client.getUsername() == null) {
      JOptionPane.showMessageDialog(this, "No estás conectado", "Error", JOptionPane.ERROR_MESSAGE);
      return;
    }

    String selected = listaContactos.getSelectedValue();
    if (selected == null) {
      JOptionPane.showMessageDialog(this, "Selecciona un contacto para eliminar", "Aviso", JOptionPane.INFORMATION_MESSAGE);
      return;
    }

    // Extraer username (formato: "username:STATUS" o solo "username")
    String contactUsername = selected.split(":")[0].trim();

    int confirm = JOptionPane.showConfirmDialog(this, 
        "¿Eliminar contacto: " + contactUsername + "?", 
        "Confirmar", 
        JOptionPane.YES_NO_OPTION);
    if (confirm != JOptionPane.YES_OPTION) {
      return;
    }

    lblEstado.setText("Eliminando contacto...");

    WireMessage msg = WireMessage.of("REMOVE_CONTACT");
    msg.from = client.getUsername();
    msg.payload.put("contactUsername", contactUsername);
    client.enviarMensaje(msg);

    // Refrescar después de un momento
    Timer timer = new Timer(500, e -> cargarContactos());
    timer.setRepeats(false);
    timer.start();
  }

  public void actualizarContactos(String contactsStr) {
    System.out.println("ContactosForm.actualizarContactos: " + contactsStr);
    SwingUtilities.invokeLater(() -> {
      try {
        modeloContactos.clear();
        if (contactsStr != null && !contactsStr.isEmpty()) {
          String[] parts = contactsStr.split(",");
          System.out.println("Contactos recibidos: " + parts.length);
          for (String part : parts) {
            if (!part.isEmpty()) {
              System.out.println("Añadiendo contacto: " + part.trim());
              modeloContactos.addElement(part.trim());
            }
          }
        } else {
          System.out.println("No hay contactos para mostrar");
        }
        lblEstado.setText(modeloContactos.getSize() + " contactos");
        System.out.println("Estado actualizado: " + modeloContactos.getSize() + " contactos");
        
        // Forzar actualización visual
        listaContactos.updateUI();
        repaint();
      } catch (Exception e) {
        System.out.println("Error actualizando contactos: " + e.getMessage());
        e.printStackTrace();
      }
    });
  }

  // Renderer personalizado para mostrar estado online/offline con colores
  private class ContactoListCellRenderer extends DefaultListCellRenderer {
    @Override
    public Component getListCellRendererComponent(JList<?> list, Object value, int index,
        boolean isSelected, boolean cellHasFocus) {
      super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
      
      String texto = value.toString();
      if (texto.contains(":ONLINE")) {
        setForeground(new Color(0, 128, 0)); // Verde para online
        setText(texto.replace(":ONLINE", " ●"));
      } else if (texto.contains(":OFFLINE")) {
        setForeground(Color.GRAY); // Gris para offline
        setText(texto.replace(":OFFLINE", " ○"));
      }
      
      return this;
    }
  }
}
