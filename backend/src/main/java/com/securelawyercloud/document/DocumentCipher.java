package com.securelawyercloud.document;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import javax.crypto.*;
import javax.crypto.spec.*;
import java.security.*;
import java.util.*;

@Component
public class DocumentCipher {
    private final SecretKey key;
    private final String keyId;
    private final SecureRandom random=new SecureRandom();
    public DocumentCipher(@Value("${app.documents.key}") String encoded,@Value("${app.documents.key-id}") String keyId) {
        try {
            byte[] bytes=Base64.getDecoder().decode(encoded);
            if(bytes.length!=32 || !keyId.matches("[A-Za-z0-9_-]{1,32}"))throw new IllegalArgumentException();
            key=new SecretKeySpec(bytes,"AES");Arrays.fill(bytes,(byte)0);this.keyId=keyId;
        } catch(IllegalArgumentException e){throw new IllegalStateException("DOCUMENT_AES_KEY must be exactly 32 random bytes in Base64; DOCUMENT_KEY_ID must be a short identifier.");}
    }
    public String keyId(){return keyId;}
    public byte[] nonce(){byte[] nonce=new byte[12];random.nextBytes(nonce);return nonce;}
    public byte[] encrypt(byte[] plain,byte[] nonce,byte[] aad){return crypt(Cipher.ENCRYPT_MODE,plain,nonce,aad);}
    public byte[] decrypt(byte[] encrypted,byte[] nonce,byte[] aad,String id){
        if(!keyId.equals(id))throw new SecurityException("Document key unavailable");
        return crypt(Cipher.DECRYPT_MODE,encrypted,nonce,aad);
    }
    private byte[] crypt(int mode,byte[] input,byte[] nonce,byte[] aad){
        try{if(nonce.length!=12)throw new SecurityException("Invalid nonce");
            var cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(mode,key,new GCMParameterSpec(128,nonce));
            cipher.updateAAD(aad);return cipher.doFinal(input);
        }catch(GeneralSecurityException e){throw new SecurityException("Document encryption or integrity verification failed");}
    }
    public static String checksum(byte[] bytes){
        try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));}
        catch(NoSuchAlgorithmException e){throw new IllegalStateException(e);}
    }
    public static boolean matchesChecksum(byte[] bytes,String expected){
        try{return MessageDigest.isEqual(HexFormat.of().parseHex(checksum(bytes)),HexFormat.of().parseHex(expected));}
        catch(IllegalArgumentException e){return false;}
    }
}
