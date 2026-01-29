package Protocolo;

import java.util.HashMap;
import java.util.Map;

/**
 * Mensaje “wire” genérico para enviar como JSON via writeUTF/readUTF.
 *
 * Nota: el contenido E2E debe ir cifrado en payload (por ejemplo payload.ciphertext).
 */
public class WireMessage {
  public String type;            // e.g. REGISTER, LOGIN, DM, KEY_OFFER, KEY_ANSWER, ACK_DELIVERED, ACK_READ
  public String requestId;       // opcional para correlación
  public String from;            // username
  public String to;              // username (para DM / key exchange)
  public long ts;                // epoch millis (servidor o cliente)
  public Map<String, Object> payload = new HashMap<>();

  public WireMessage() {}

  public static WireMessage of(String type) {
    WireMessage m = new WireMessage();
    m.type = type;
    return m;
  }
}

