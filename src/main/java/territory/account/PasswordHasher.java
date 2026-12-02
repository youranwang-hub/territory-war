package territory.account;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.*;

final class PasswordHasher {
    static final int ITERATIONS=600_000;
    private static final SecureRandom RANDOM=new SecureRandom();
    static byte[] salt(){byte[] salt=new byte[16];RANDOM.nextBytes(salt);return salt;}
    static byte[] hash(char[] password,byte[] salt,int iterations){
        PBEKeySpec spec=new PBEKeySpec(password,salt,iterations,256);
        try{return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();}
        catch(GeneralSecurityException e){throw new IllegalStateException("Password hashing unavailable",e);}
        finally{spec.clearPassword();}
    }
    static boolean matches(char[] password,byte[] salt,int iterations,byte[] expected){
        return MessageDigest.isEqual(expected,hash(password,salt,iterations));
    }
}
