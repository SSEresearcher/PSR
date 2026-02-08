package utils;


import java.io.FileOutputStream;
import java.io.IOException;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;

import javax.crypto.SecretKey;

import static utils.Setting.secretKeyPath;


public class secretKeyGenerator {

	public static SecretKey Key;

	public secretKeyGenerator() throws IOException, NoSuchAlgorithmException{
		javax.crypto.KeyGenerator keyGenerator = javax.crypto.KeyGenerator.getInstance("AES");
		keyGenerator.init(128, new SecureRandom());
		Key = keyGenerator.generateKey();
		byte[] keyBytes = Key.getEncoded();
		FileOutputStream fos1 = new FileOutputStream(secretKeyPath);
		fos1.write(keyBytes);
		fos1.close();
		System.out.println("The security key has been stored in the target path: " + secretKeyPath);
	}

	public static void main(String[] args) throws IOException, NoSuchAlgorithmException {
		new secretKeyGenerator();
	}
}