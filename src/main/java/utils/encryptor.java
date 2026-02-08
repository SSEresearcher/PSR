package utils;


import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.FileInputStream;
import java.io.IOException;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.zip.GZIPInputStream;

import javax.crypto.BadPaddingException;
import javax.crypto.Cipher;
import javax.crypto.IllegalBlockSizeException;
import javax.crypto.NoSuchPaddingException;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

public class encryptor {
	// 加密文件 (文件存储没有编码)
	public static byte[] EncryptFile(byte[] file) throws NoSuchAlgorithmException, NoSuchPaddingException,
			InvalidKeyException, IllegalBlockSizeException, BadPaddingException, IOException {

		SecretKey secretKey = ReadFileKey();

		Cipher cipher = Cipher.getInstance("AES/ECB/PKCS5Padding");
		cipher.init(Cipher.ENCRYPT_MODE, secretKey);

		byte[] encryptedbytes = cipher.doFinal(file);
		return encryptedbytes;
	}

	// 解密文件 (文件存储没有编码)
	public static byte[] DecryptFile(byte[] Encfile) throws NoSuchAlgorithmException, NoSuchPaddingException,
			InvalidKeyException, IllegalBlockSizeException, BadPaddingException, IOException {

		SecretKey secretKey = ReadFileKey();

		Cipher cipher = Cipher.getInstance("AES/ECB/PKCS5Padding");
		cipher.init(Cipher.DECRYPT_MODE, secretKey);

		byte[] bytesfile = cipher.doFinal(Encfile);
		return bytesfile;
	}

	// 解压缩
	public static byte[] decompress(byte[] compressedData) throws IOException {
		ByteArrayInputStream byteStream = new ByteArrayInputStream(compressedData);
		try (GZIPInputStream gzipStream = new GZIPInputStream(byteStream);
				ByteArrayOutputStream outStream = new ByteArrayOutputStream()) {
			byte[] buffer = new byte[4096];
			int len;
			while ((len = gzipStream.read(buffer)) > 0) {
				outStream.write(buffer, 0, len);
			}
			return outStream.toByteArray();
		}
	}

	public static SecretKey ReadFileKey() throws IOException {
		FileInputStream FIS = new FileInputStream(Setting.secretKeyPath);
		byte[] Key = FIS.readAllBytes();
		SecretKey secretKey = new SecretKeySpec(Key, "AES");
		FIS.close();
		return secretKey;
	}

	// 异或操作，输入必须长度一致
	public static byte[] xor(byte[] a, byte[] b) {
		if (a.length != b.length) {
			throw new IllegalArgumentException("长度不一致，无法进行异或操作");
		}
		byte[] result = new byte[a.length];
		for (int i = 0; i < a.length; i++) {
			result[i] = (byte) (a[i] ^ b[i]);
		}
		return result;
	}

	// XOR with 0-padding
	public static byte[] xorWithZeroPadding(byte[] a, byte[] b) {
		int maxLength = Math.max(a.length, b.length);
		byte[] paddedA = Arrays.copyOf(a, maxLength); // 右侧自动填 0
		byte[] paddedB = Arrays.copyOf(b, maxLength);
		return xor(paddedA, paddedB);
	}

	// 恢复并自动去除填充
	public static byte[] recoverOriginal(byte[] All, byte[] Partial) {
		int maxLength = Math.max(All.length, Partial.length);
		byte[] recovered = null;
		byte[] padded = null;
		if (All.length > Partial.length) {
			padded = Arrays.copyOf(Partial, maxLength);
			recovered = xor(All, padded);
		} else if (All.length < Partial.length) {
			padded = Arrays.copyOf(All, maxLength);
			recovered = xor(padded, Partial);
		} else {
			recovered = xor(All, Partial);
		}
		return stripTrailingZeros(recovered);
	}

	// 去除密文尾部的 0（智能截断填充）
	public static byte[] stripTrailingZeros(byte[] input) {
		int i = input.length - 1;
		while (i >= 0 && input[i] == 0) {
			i--;
		}
		return Arrays.copyOf(input, i + 1);
	}

	public static void main(String[] args) throws InvalidKeyException, NoSuchAlgorithmException, NoSuchPaddingException,
			IllegalBlockSizeException, BadPaddingException, IOException {
//		String aString = "eqwewq";
//		byte[] a = aString.getBytes();
//		byte[] ea = EncryptFile(a);
//		System.err.println(new String(ea));
//		byte[] b = DecryptFile(ea);
//		System.out.println(new String(b));
		System.out.println("  ");
	}

}
