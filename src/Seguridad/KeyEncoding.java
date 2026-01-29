package Seguridad;

import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

public class KeyEncoding {
  public static String publicKeyToBase64(PublicKey key) {
    return Base64.getEncoder().encodeToString(key.getEncoded());
  }

  public static PublicKey publicKeyFromBase64(String base64) throws Exception {
    byte[] bytes = Base64.getDecoder().decode(base64);
    X509EncodedKeySpec spec = new X509EncodedKeySpec(bytes);
    return KeyFactory.getInstance("EC").generatePublic(spec);
  }
}

