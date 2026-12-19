package dev.revaaa.shell;
import java.security.*;
import java.util.Arrays;
import javax.crypto.*;
import javax.crypto.spec.*;

public final class VaultCrypto {
    static final int SALT=16, IV=12, ROUNDS=600000;
    private static final byte[] MAGIC={82,86,65,1};
    private static final SecureRandom RNG=new SecureRandom();
    private VaultCrypto(){}
    public static byte[] salt(){byte[] s=new byte[SALT]; RNG.nextBytes(s); return s;}
    public static byte[] key(char[] password, byte[] salt) throws GeneralSecurityException {
        if(salt.length!=SALT) throw new GeneralSecurityException("Bad salt");
        PBEKeySpec spec=new PBEKeySpec(password,salt,ROUNDS,256);
        try{return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();}
        finally{spec.clearPassword();}
    }
    public static byte[] readSalt(byte[] data) throws GeneralSecurityException {
        validate(data); return Arrays.copyOfRange(data,4,4+SALT);
    }
    private static void validate(byte[] data) throws GeneralSecurityException{
        if(data.length<4+SALT+IV+16 || !Arrays.equals(MAGIC,Arrays.copyOf(data,4))) throw new GeneralSecurityException("Invalid vault");
    }
    public static byte[] seal(byte[] plaintext,byte[] key,byte[] salt)throws GeneralSecurityException{
        if(salt.length!=SALT || key.length!=32)throw new GeneralSecurityException("Invalid key or salt");
        byte[] iv=new byte[IV]; RNG.nextBytes(iv);
        byte[] header=new byte[4+SALT+IV];
        System.arraycopy(MAGIC,0,header,0,4); System.arraycopy(salt,0,header,4,SALT); System.arraycopy(iv,0,header,4+SALT,IV);
        Cipher c=Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.ENCRYPT_MODE,new SecretKeySpec(key,"AES"),new GCMParameterSpec(128,iv));
        c.updateAAD(header); byte[] enc=c.doFinal(plaintext);
        byte[] result=Arrays.copyOf(header,header.length+enc.length); System.arraycopy(enc,0,result,header.length,enc.length); return result;
    }
    public static byte[] open(byte[] data,byte[] key)throws GeneralSecurityException{
        validate(data); int h=4+SALT+IV; byte[] iv=Arrays.copyOfRange(data,4+SALT,h);
        Cipher c=Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.DECRYPT_MODE,new SecretKeySpec(key,"AES"),new GCMParameterSpec(128,iv));
        c.updateAAD(data,0,h); return c.doFinal(data,h,data.length-h);
    }
    public static void wipe(byte[] key){if(key!=null)Arrays.fill(key,(byte)0);}
}
