package Seguridad;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * AES/GCM/NoPadding.
 *
 * Formato de salida: Base64( IV(12 bytes) || ciphertext+tag )
 */
public class AlgoritmoAES {
  private static final int AES_BITS = 128;
  private static final int IV_BYTES = 12;     // recomendado para GCM
  private static final int TAG_BITS = 128;    // 16 bytes tag

  public static SecretKey generateKey() throws Exception {
    KeyGenerator gen = KeyGenerator.getInstance("AES");
    gen.init(AES_BITS);
    return gen.generateKey();
  }

  public static byte[] generateIV() {
    byte[] iv = new byte[IV_BYTES];
    new SecureRandom().nextBytes(iv);
    return iv;
  }

  public static String encrypt(String plaintext, SecretKey key, byte[] iv) throws Exception {
    Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
    GCMParameterSpec spec = new GCMParameterSpec(TAG_BITS, iv);
    cipher.init(Cipher.ENCRYPT_MODE, key, spec);

    byte[] cipherText = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));

    byte[] result = new byte[iv.length + cipherText.length];
    System.arraycopy(iv, 0, result, 0, iv.length);
    System.arraycopy(cipherText, 0, result, iv.length, cipherText.length);

    return Base64.getEncoder().encodeToString(result);
  }

  public static String decrypt(String base64Cipher, SecretKey key) throws Exception {
    byte[] data = Base64.getDecoder().decode(base64Cipher);

    byte[] iv = new byte[IV_BYTES];
    System.arraycopy(data, 0, iv, 0, IV_BYTES);

    byte[] cipherText = new byte[data.length - IV_BYTES];
    System.arraycopy(data, IV_BYTES, cipherText, 0, cipherText.length);

    Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
    GCMParameterSpec spec = new GCMParameterSpec(TAG_BITS, iv);
    cipher.init(Cipher.DECRYPT_MODE, key, spec);

    byte[] plain = cipher.doFinal(cipherText);
    return new String(plain, StandardCharsets.UTF_8);
  }
}

