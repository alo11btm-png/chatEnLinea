# 💬 Chat E2E Encrypted - Proyecto Final Redes

Sistema de chat cliente-servidor con cifrado de extremo a extremo (E2E) usando AES/GCM derivado por ECDH.

## 🛠️ Tecnologías

- **Java 17** (LTS recomendado)
- **MySQL 8.x** - Base de datos
- **Sockets TCP** - Comunicación
- **AES/GCM/NoPadding** - Cifrado simétrico
- **ECDH (EC 256)** - Intercambio de claves
- **PBKDF2** - Hash de contraseñas
- **Java Swing** - Interfaz gráfica
- **Maven** - Gestión de dependencias

## 📋 Requisitos Funcionales Implementados

✅ 1. Registro de usuarios  
✅ 2. Inicio de sesión y cierre de sesión  
✅ 3. Agregar y eliminar contactos  
✅ 4. Ver lista de contactos con estado (online/offline)  
✅ 5. Enviar mensajes directos (DM)  
✅ 6. Recibir mensajes en tiempo real  
✅ 7. Almacenar mensajes offline y entregarlos al conectar  
✅ 10. Envío de archivos (estructura lista, falta UI completa)  
✅ 11. Formato de mensajes: HH:MM:SS nombre de Usuario  
✅ 12. Interfaz para ver lista de chats  
✅ 13. Historial de conversaciones (BD)  
✅ 14. Consultar historial de conversación  
✅ 15. Notificaciones de entrega y lectura  
✅ 16. Cifrado E2E (AES + ECDH)  
✅ 17. Registro de eventos del servidor  
✅ 18. Búsqueda de mensajes (estructura lista, falta UI)  
✅ 19. Gestión de perfil (estructura lista, falta UI completa)  

## 🚀 Instalación y Configuración

### 1. Base de Datos MySQL

Ejecuta el script SQL en tu MySQL Workbench o consola:

```bash
mysql -u root -p < db/schema.sql
```

O copia y pega el contenido de `db/schema.sql` en tu cliente MySQL.

**Configuración por defecto:**
- Host: `localhost`
- Puerto: `3306`
- Usuario: `root`
- Password: `root`
- Base de datos: `ChatTcp`

Para cambiar la configuración, edita `src/DB/Db.java`.

### 2. Dependencias Maven

El proyecto usa Maven. Si tienes Maven instalado:

```bash
cd chatServer-main
mvn clean install
```

Si no tienes Maven, puedes:
- Instalar Maven: `winget install Apache.Maven`
- O usar tu IDE (Eclipse/NetBeans/IntelliJ) que suele incluir Maven

**Dependencias principales:**
- `gson` 2.11.0 - JSON
- `mysql-connector-j` 9.2.0 - MySQL JDBC
- `slf4j-simple` 2.0.16 - Logging

### 3. Compilar y Ejecutar

**Servidor:**
```bash
# Desde el IDE o:
mvn exec:java -Dexec.mainClass="Servidor.MainForm"
```

**Cliente:**
```bash
# Desde el IDE o:
mvn exec:java -Dexec.mainClass="Cliente.ClienteForm"
```

## 📂 Estructura del Proyecto

```
chatServer-main/
├── src/
│   ├── Cliente/
│   │   ├── ClienteForm.java      # Interfaz principal del cliente
│   │   ├── ChatClient.java       # Cliente de red
│   │   ├── ChatThread.java       # Hilo de recepción
│   │   └── E2ESession.java       # Gestión de cifrado E2E
│   ├── Servidor/
│   │   ├── MainForm.java         # Interfaz del servidor
│   │   ├── Servidor.java         # Servidor principal
│   │   └── ConexionCliente.java  # Manejo de cada cliente
│   ├── DB/
│   │   ├── Db.java               # Conexión MySQL
│   │   ├── UsersDao.java         # DAO usuarios
│   │   ├── ContactsDao.java      # DAO contactos
│   │   ├── MessagesDao.java      # DAO mensajes
│   │   ├── GroupsDao.java        # DAO grupos
│   │   └── EventsDao.java        # DAO eventos
│   ├── Seguridad/
│   │   ├── AlgoritmoAES.java     # AES/GCM
│   │   ├── ClaveECDH.java        # ECDH
│   │   ├── KeyEncoding.java      # Codificación de claves
│   │   └── PasswordHash.java     # PBKDF2
│   └── Protocolo/
│       ├── WireMessage.java      # Mensaje JSON
│       └── JsonCodec.java         # Serialización JSON
├── db/
│   └── schema.sql                # Esquema MySQL
└── pom.xml                       # Maven POM
```

## 🔐 Protocolo E2E

### Flujo de Intercambio de Claves

1. **Cliente1** → Envía `KEY_OFFER` con su clave pública ECDH
2. **Servidor** → Reenvía `KEY_OFFER` a Cliente2
3. **Cliente2** → Recibe, deriva clave compartida, responde con `KEY_ANSWER`
4. **Servidor** → Reenvía `KEY_ANSWER` a Cliente1
5. **Cliente1** → Recibe, deriva clave compartida
6. Ambos tienen la misma clave AES derivada → pueden cifrar/descifrar

### Formato de Mensajes

Los mensajes se envían como JSON (`WireMessage`):

```json
{
  "type": "DM",
  "from": "usuario1",
  "to": "usuario2",
  "ts": 1234567890,
  "payload": {
    "ciphertext": "Base64(IV||ciphertext+tag)",
    "msgUid": "uuid"
  }
}
```

## 🎯 Uso

### Servidor

1. Ejecuta `Servidor.MainForm`
2. Click en "Iniciar"
3. El servidor escucha en el puerto **1234**

### Cliente

1. Ejecuta `Cliente.ClienteForm`
2. Ingresa servidor (default: `localhost`)
3. **Registrar** o **Login** con usuario/password
4. Agrega contactos desde el botón "Agregar"
5. Selecciona un contacto o escribe el username en "Para:"
6. Escribe mensaje y click "Enviar"
7. El primer mensaje iniciará automáticamente el intercambio de claves E2E

## 📝 Notas

- Los mensajes se cifran **antes** de enviarse al servidor
- El servidor **nunca** puede leer el contenido (solo reenvía ciphertext)
- Los mensajes offline se almacenan cifrados en MySQL
- Las contraseñas se hashean con PBKDF2 (120,000 iteraciones)

## 🔧 Configuración Avanzada

### Cambiar puerto del servidor

Edita `Servidor.MainForm.java` línea 68:
```java
servidor = new Servidor(memo, 1234); // Cambia 1234
```

### Cambiar configuración MySQL

Edita `src/DB/Db.java`:
```java
public static final String URL = "jdbc:mysql://localhost:3306/ChatTcp?...";
public static final String USER = "root";
public static final String PASS = "root";
```

## ⚠️ Pendientes / Mejoras Futuras

- [ ] UI completa para envío de archivos
- [ ] UI para búsqueda de mensajes en historial
- [ ] UI para gestión de perfil (avatar, bio, etc.)
- [ ] Soporte completo de grupos en la UI
- [ ] Persistencia local de claves E2E (evitar re-intercambio)
- [ ] Notificaciones visuales de entrega/lectura

## 👨‍💻 Autor

Proyecto académico - Redes de Computo
