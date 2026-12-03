package demo.security.util;

import com.fasterxml.jackson.databind.ObjectMapper;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import javax.script.ScriptException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.*;

public class Utils {

    public static KeyPair generateKey() {
        KeyPairGenerator keyPairGen;
        try {
            keyPairGen = KeyPairGenerator.getInstance("RSA");
            keyPairGen.initialize(512);
            return keyPairGen.genKeyPair();
        } catch (NoSuchAlgorithmException e) {
            return null;
        }
    }

    private static final Path BASE_DIR = Paths.get(System.getProperty("user.dir")).normalize();

    public static void deleteFile(String fileName) throws IOException {
        if (fileName == null) {
            throw new IOException("File name must not be null");
        }
        Path filePath = BASE_DIR.resolve(fileName).normalize();

        if (!filePath.startsWith(BASE_DIR) || filePath.equals(BASE_DIR)) {
            throw new IOException("Entry is outside of the target directory");
        }

        if (!Files.isRegularFile(filePath, LinkOption.NOFOLLOW_LINKS)) {
            throw new IOException("Only regular files may be deleted");
        }

        Files.delete(filePath);
    }

    public static void executeJs(String input) throws ScriptException {
        throw new ScriptException("JavaScript execution is disabled for security reasons");
    }

    public static void encrypt(byte[] key) throws GeneralSecurityException {
        byte[] nonce = "7cVgr5cbdCZV".getBytes(StandardCharsets.UTF_8);

        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        SecretKeySpec keySpec = new SecretKeySpec(key, "AES");
        GCMParameterSpec gcmSpec = new GCMParameterSpec(128, nonce);

        cipher.init(Cipher.ENCRYPT_MODE, keySpec, gcmSpec); // Noncompliant
    }
}
