package com.lab.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/** Turns passwords into SHA-256 hashes, so that the password itself is never stored. */
public class PasswordHasher {
    private PasswordHasher(){
    }

    /**
     * @param password the password to hash
     * @return the hash, as 64 lowercase hexadecimal characters
     */
    public static String hash(String password){
        try{
            byte[] bytes = MessageDigest.getInstance("SHA-256")
                    .digest(password.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(bytes);
        }catch (NoSuchAlgorithmException e){
            throw new IllegalStateException("SHA-256 is not available" , e);
        }
    }
}
