package demo.security.util;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.commons.io.FileUtils;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import javax.script.Bindings;
import javax.script.ScriptEngine;
import javax.script.ScriptEngineManager;
import javax.script.ScriptException;
import java.io.File;
import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.*;
import java.util.regex.Pattern;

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

    private static final String TARGET_DIRECTORY;

    static {
        try {
            TARGET_DIRECTORY = new File(System.getProperty("user.dir")).getCanonicalPath() + File.separator;
        } catch (IOException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    public static void deleteFile(String fileName) throws IOException {
        File file = new File(TARGET_DIRECTORY, fileName);
        String canonicalPath = file.getCanonicalPath();

        if (!canonicalPath.startsWith(TARGET_DIRECTORY)) {
            throw new IOException("Entry is outside of the target directory");
        }

        FileUtils.forceDelete(file);
    }

    private static final Pattern SAFE_INPUT_PATTERN = Pattern.compile("^\\w+$");

    /**
     * Runs one of a fixed set of trusted scripts selected by name.
     * User input is only used to choose a constant script and never reaches the script engine.
     */
    public static Object executeJs(String input) throws ScriptException {
        if (input == null || !SAFE_INPUT_PATTERN.matcher(input).matches()) {
            throw new IllegalArgumentException("Invalid input");
        }

        final String script;
        switch (input) {
            case "version":
                script = "'1.0'";
                break;
            case "timestamp":
                script = "Date.now()";
                break;
            default:
                throw new IllegalArgumentException("Unknown script");
        }

        ScriptEngineManager manager = new ScriptEngineManager();
        ScriptEngine engine = manager.getEngineByName("JavaScript");
        if (engine == null) {
            throw new ScriptException("No JavaScript engine available");
        }
        Bindings bindings = engine.createBindings();
        return engine.eval(script, bindings);
    }

    /**
     * Encrypts with AES-GCM using a fresh random nonce; returns nonce || ciphertext.
     */
    public static byte[] encrypt(byte[] key, byte[] ptxt) throws GeneralSecurityException {
        byte[] nonce = new byte[12];
        RANDOM.nextBytes(nonce);

        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        SecretKeySpec keySpec = new SecretKeySpec(key, "AES");
        GCMParameterSpec gcmSpec = new GCMParameterSpec(128, nonce);

        cipher.init(Cipher.ENCRYPT_MODE, keySpec, gcmSpec);
        byte[] ciphertext = cipher.doFinal(ptxt);

        byte[] output = new byte[nonce.length + ciphertext.length];
        System.arraycopy(nonce, 0, output, 0, nonce.length);
        System.arraycopy(ciphertext, 0, output, nonce.length, ciphertext.length);
        return output;
    }
}
