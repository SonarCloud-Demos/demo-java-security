package demo.security.util;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.commons.io.FileUtils;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.*;

public class Utils {

    private static final SecureRandom RANDOM = new SecureRandom();

    public static KeyPair generateKey() {
        KeyPairGenerator keyPairGen;
        try {
            keyPairGen = KeyPairGenerator.getInstance("RSA");
            keyPairGen.initialize(2048);
            return keyPairGen.genKeyPair();
        } catch (NoSuchAlgorithmException e) {
            return null;
        }
    }

    private static final Path BASE_DIR = Paths.get(System.getProperty("user.dir")).normalize();

    public static void deleteFile(String fileName) throws IOException {
        if (fileName == null || fileName.trim().isEmpty()) {
            throw new IOException("A file name is required");
        }
        Path target = BASE_DIR.resolve(fileName).normalize();
        if (!target.startsWith(BASE_DIR) || target.equals(BASE_DIR)) {
            throw new IOException("Entry is outside of the target directory");
        }
        if (Files.exists(target, LinkOption.NOFOLLOW_LINKS)) {
            Path realBase = BASE_DIR.toRealPath();
            Path realTarget = target.toRealPath();
            if (!realTarget.startsWith(realBase) || realTarget.equals(realBase)) {
                throw new IOException("Entry is outside of the target directory");
            }
            if (Files.isDirectory(realTarget)) {
                throw new IOException("Refusing to delete a directory");
            }
        }
        FileUtils.forceDelete(target.toFile());
    }

    public static void executeJs(String input) {
        throw new UnsupportedOperationException("Executing user-supplied scripts is disabled for security reasons");
    }

    public static void encrypt(byte[] key, byte[] ptxt) throws Exception {
        byte[] nonce = new byte[12];
        RANDOM.nextBytes(nonce);

        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        SecretKeySpec keySpec = new SecretKeySpec(key, "AES");
        GCMParameterSpec gcmSpec = new GCMParameterSpec(128, nonce);

        cipher.init(Cipher.ENCRYPT_MODE, keySpec, gcmSpec);
    }
}
