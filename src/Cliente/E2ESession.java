package Cliente;

import Seguridad.*;
import java.security.PublicKey;
import java.util.HashMap;
import java.util.Map;
import javax.crypto.SecretKey;

/**
 * Maneja sesiones E2E para cada conversación (1:1 o grupo).
 * Cada conversación tiene su propia clave compartida derivada por ECDH.
 */
public class E2ESession {
  private Map<String, SecretKey> sharedKeys; // "username" o "group:groupId" -> clave AES
  private ClaveECDH localKeyPair;

  public E2ESession() throws Exception {
    sharedKeys = new HashMap<>();
    localKeyPair = new ClaveECDH();
  }

  public String getPublicKeyBase64() throws Exception {
    return KeyEncoding.publicKeyToBase64(localKeyPair.getPublicKey());
  }

  /**
   * Inicia el intercambio de claves: envía nuestra clave pública al destinatario.
   */
  public void iniciarKeyExchange(String destinatario) {
    // La clave se derivará cuando recibamos la respuesta (KEY_ANSWER)
  }

  /**
   * Procesa KEY_OFFER: recibimos la clave pública del remitente.
   * Deriva la clave compartida y responde con nuestra clave pública.
   */
  public String procesarKeyOffer(String remitente, String publicKeyBase64) throws Exception {
    PublicKey remotePubKey = KeyEncoding.publicKeyFromBase64(publicKeyBase64);
    SecretKey sharedKey = localKeyPair.generateSharedKey(remotePubKey);
    sharedKeys.put(remitente, sharedKey);
    
    // Responder con nuestra clave pública
    return getPublicKeyBase64();
  }

  /**
   * Procesa KEY_ANSWER: recibimos la clave pública del destinatario.
   * Deriva la clave compartida.
   */
  public void procesarKeyAnswer(String destinatario, String publicKeyBase64) throws Exception {
    PublicKey remotePubKey = KeyEncoding.publicKeyFromBase64(publicKeyBase64);
    SecretKey sharedKey = localKeyPair.generateSharedKey(remotePubKey);
    sharedKeys.put(destinatario, sharedKey);
  }

  /**
   * Cifra un mensaje para un destinatario usando la clave compartida.
   */
  public String cifrarMensaje(String destinatario, String plaintext) throws Exception {
    SecretKey key = sharedKeys.get(destinatario);
    if (key == null) {
      throw new IllegalStateException("No hay clave compartida con " + destinatario + ". Inicia el intercambio de claves primero.");
    }
    byte[] iv = AlgoritmoAES.generateIV();
    return AlgoritmoAES.encrypt(plaintext, key, iv);
  }

  /**
   * Descifra un mensaje de un remitente usando la clave compartida.
   */
  public String descifrarMensaje(String remitente, String ciphertext) throws Exception {
    SecretKey key = sharedKeys.get(remitente);
    if (key == null) {
      throw new IllegalStateException("No hay clave compartida con " + remitente);
    }
    return AlgoritmoAES.decrypt(ciphertext, key);
  }

  public boolean tieneClaveCompartida(String usuario) {
    return sharedKeys.containsKey(usuario);
  }
}
