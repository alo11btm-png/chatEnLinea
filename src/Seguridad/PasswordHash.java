package Seguridad;

import java.security.SecureRandom;
import java.util.Arrays;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public class PasswordHash {
  private static final int SALT_BYTES = 16;
  private static final int KEY_BITS = 256; // 32 bytes
  private static final String ALGO = "PBKDF2WithHmacSHA256";

  public static byte[] newSalt() {
    byte[] salt = new byte[SALT_BYTES];
    new SecureRandom().nextBytes(salt);
    return salt;
  }

  public static byte[] pbkdf2(char[] password, byte[] salt, int iterations) throws Exception {
    PBEKeySpec spec = new PBEKeySpec(password, salt, iterations, KEY_BITS);
    SecretKeyFactory skf = SecretKeyFactory.getInstance(ALGO);
    return skf.generateSecret(spec).getEncoded();
  }

  public static boolean verify(char[] password, byte[] salt, int iterations, byte[] expectedHash) throws Exception {
    byte[] got = pbkdf2(password, salt, iterations);
    boolean ok = Arrays.equals(got, expectedHash);
    Arrays.fill(got, (byte) 0);
    return ok;
  }
}

