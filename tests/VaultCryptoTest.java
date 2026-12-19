package dev.revaaa.shell;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
public class VaultCryptoTest{
    public static void main(String[] args)throws Exception{
        byte[] salt=VaultCrypto.salt(),key=VaultCrypto.key("test password long enough".toCharArray(),salt);
        byte[] data="Private memory sample".getBytes(StandardCharsets.UTF_8);
        byte[] encrypted=VaultCrypto.seal(data,key,salt),second=VaultCrypto.seal(data,key,salt);
        if(Arrays.equals(encrypted,second))throw new AssertionError("nonce reuse");
        if(!Arrays.equals(salt,VaultCrypto.readSalt(encrypted)))throw new AssertionError("salt");
        if(!Arrays.equals(data,VaultCrypto.open(encrypted,key)))throw new AssertionError("round trip");
        byte[] wrong=VaultCrypto.key("different password".toCharArray(),salt);
        try{VaultCrypto.open(encrypted,wrong);throw new AssertionError("wrong password accepted");}catch(java.security.GeneralSecurityException expected){}
        encrypted[encrypted.length-1]^=1;
        try{VaultCrypto.open(encrypted,key);throw new AssertionError("modified ciphertext accepted");}catch(java.security.GeneralSecurityException expected){}
        VaultCrypto.wipe(key);VaultCrypto.wipe(wrong);System.out.println("PASS: round trip, fresh IV, salt, wrong password, ciphertext authentication");
    }
}
