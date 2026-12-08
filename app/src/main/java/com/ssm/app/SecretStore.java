package com.ssm.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

public final class SecretStore {
    private static final String ALIAS = "ssm_notion_key";
    private static final String PREFS = "ssm_secure";
    private static final String NOTION = "notion";
    private static final String KEY_STORE = "AndroidKeyStore";
    private static final String CIPHER = "AES/GCM/NoPadding";

    private SecretStore() {}

    public static synchronized void saveNotionToken(Context context, String token) throws Exception {
        if (token == null || token.trim().isEmpty()) {
            clearNotionToken(context);
            return;
        }
        Cipher cipher = Cipher.getInstance(CIPHER);
        cipher.init(Cipher.ENCRYPT_MODE, getKey(true));
        byte[] encrypted = cipher.doFinal(token.trim().getBytes(StandardCharsets.UTF_8));
        String packed = Base64.encodeToString(cipher.getIV(), Base64.NO_WRAP) + ":"
                + Base64.encodeToString(encrypted, Base64.NO_WRAP);
        if (!prefs(context).edit().putString(NOTION, packed).commit()) {
            throw new IOException("Notion 토큰을 저장할 수 없습니다.");
        }
    }

    public static synchronized void clearNotionToken(Context context) throws Exception {
        if (!prefs(context).edit().remove(NOTION).commit()) {
            throw new IOException("Notion 토큰을 삭제할 수 없습니다.");
        }
        KeyStore store = KeyStore.getInstance(KEY_STORE);
        store.load(null);
        store.deleteEntry(ALIAS);
    }

    public static synchronized String getNotionToken(Context context) {
        String packed = prefs(context).getString(NOTION, null);
        if (packed == null) return null;
        try {
            String[] parts = packed.split(":", 2);
            SecretKey key = getKey(false);
            if (parts.length != 2 || key == null) return null;
            Cipher cipher = Cipher.getInstance(CIPHER);
            cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(128, Base64.decode(parts[0], Base64.NO_WRAP)));
            byte[] clear = cipher.doFinal(Base64.decode(parts[1], Base64.NO_WRAP));
            return new String(clear, StandardCharsets.UTF_8);
        } catch (Exception error) {
            return null;
        }
    }

    public static boolean hasNotionToken(Context context) {
        return getNotionToken(context) != null;
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    private static SecretKey getKey(boolean createIfMissing) throws Exception {
        KeyStore store = KeyStore.getInstance(KEY_STORE);
        store.load(null);
        if (store.containsAlias(ALIAS)) return (SecretKey) store.getKey(ALIAS, null);
        if (!createIfMissing) return null;
        KeyGenerator generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEY_STORE);
        generator.init(new KeyGenParameterSpec.Builder(ALIAS,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .build());
        return generator.generateKey();
    }
}
