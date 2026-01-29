package Seguridad;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.MessageDigest;
import java.security.PublicKey;
import javax.crypto.KeyAgreement;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

/**
 * ECDH (EC 256) + KDF simple (SHA-256) -> AES-128.
 */
public class ClaveECDH {
  private final KeyPair keyPair;

  public ClaveECDH() throws Exception {
    KeyPairGenerator kpg = KeyPairGenerator.getInstance("EC");
    kpg.initialize(256);
    keyPair = kpg.generateKeyPair();
  }

  public PublicKey getPublicKey() {
    return keyPair.getPublic();
  }

  public SecretKey generateSharedKey(PublicKey remotePublicKey) throws Exception {
    KeyAgreement ka = KeyAgreement.getInstance("ECDH");
    ka.init(keyPair.getPrivate());
    ka.doPhase(remotePublicKey, true);

    byte[] sharedSecret = ka.generateSecret();

    MessageDigest sha256 = MessageDigest.getInstance("SHA-256");
    byte[] hash = sha256.digest(sharedSecret);

    return new SecretKeySpec(hash, 0, 16, "AES");
  }
}

