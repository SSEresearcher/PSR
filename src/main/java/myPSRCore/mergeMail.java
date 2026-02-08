package myPSRCore;

import utils.encryptor;
import utils.Setting;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.sql.Blob;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.zip.GZIPOutputStream;

import javax.crypto.BadPaddingException;
import javax.crypto.IllegalBlockSizeException;
import javax.crypto.NoSuchPaddingException;

public class mergeMail {
	// Merge documents(mails) that contain the same keyword

	public static void main(String[] args) throws SQLException, IOException, InvalidKeyException,
			NoSuchAlgorithmException, NoSuchPaddingException, IllegalBlockSizeException, BadPaddingException {

	}

	public static void merge() throws SQLException, IOException, InvalidKeyException, NoSuchAlgorithmException,
			NoSuchPaddingException, IllegalBlockSizeException, BadPaddingException {
		Connection conn = DriverManager.getConnection(Setting.JDBC_URL, Setting.DB_USER, Setting.DB_PASSWORD);
		initKeywordMergedFilesTable(conn);	// Create an empty table named keywordmergedfiles

		Set<String> keywords = getAllKeywords(conn); // Get all keywords from the dataset

		for (String keyword : keywords) {
			List<String> fileIds = getFileIdsForKeyword(conn, keyword);	// Get all FileIDs (document identifiers) corresponding to the keyword

			ByteArrayOutputStream combinedContent = new ByteArrayOutputStream();
			for (String fileId : fileIds) {
				// Merge all plaintext emails corresponding to a single keyword
				byte[] encrypted = getFileContentById(conn, fileId); // Get encrypted content of the email corresponding to FileID
				if (encrypted != null && encrypted.length > 0) {
					byte[] decrypted = encryptor.DecryptFile(encrypted);
					if (decrypted != null && decrypted.length > 0) {
						combinedContent.write(
								("\n ================" + fileId + "===================\n").getBytes());
						combinedContent.write(decrypted);
					}
				}
			}
			// merge >> compress >> encrypt
			byte[] mergedBytes = combinedContent.toByteArray();
			byte[] compressedBytes = compress(mergedBytes);
			byte[] encryptedFinal = encryptor.EncryptFile(compressedBytes);

			// Insert the encrypted merged file into the keywordmergedfiles table
			insertMergedResult(conn, keyword, encryptedFinal);
			System.out.println("The encrypted merged file for keyword'" + keyword +"' has been inserted into the database.");
		}

		System.out.println("All keywords processed successfully!");

	}

	/**
	 * @return	Return all distinct keywords from the keyword_email table (i.e., all distinct keywords in the dataset)
	 */
	private static Set<String> getAllKeywords(Connection conn) throws SQLException {
		Set<String> keywords = new HashSet<>();
		String sql = "SELECT DISTINCT keyword FROM keyword_email";
		try (Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {
			while (rs.next()) {
				keywords.add(rs.getString("keyword"));
			}
		}
		return keywords;
	}


	private static List<String> getFileIdsForKeyword(Connection conn, String keyword) throws SQLException {
		List<String> fileIds = new ArrayList<>();
		String sql = "SELECT file_id FROM keyword_email WHERE keyword = ?";
		try (PreparedStatement ps = conn.prepareStatement(sql)) {
			ps.setString(1, keyword);
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					fileIds.add(rs.getString("file_id"));
				}
			}
		}
		return fileIds;
	}

	/**
	 * @param fileId  FileID of the email to read
	 *
	 * @return Return the content of the email corresponding to the fileId in the emaildatasets table
	 */
	private static byte[] getFileContentById(Connection conn, String fileId) throws SQLException, IOException {
		String sql = "SELECT file_content FROM emaildatasets WHERE file_id = ?";
		try (PreparedStatement ps = conn.prepareStatement(sql)) {
			ps.setString(1, fileId);
			try (ResultSet rs = ps.executeQuery()) {
				if (rs.next()) {
					Blob blob = rs.getBlob("file_content");
					return blob.getBytes(1, (int) blob.length());
				}
			}
		}
		return null;
	}

	// Compress byte[] type data
	private static byte[] compress(byte[] data) throws IOException {
		ByteArrayOutputStream byteStream = new ByteArrayOutputStream();
		try (GZIPOutputStream gzipStream = new GZIPOutputStream(byteStream)) {
			gzipStream.write(data);
		}
		return byteStream.toByteArray();
	}

	/**
	 * @param keyword			Target keyword
	 * @param compressedContent Encrypted merged file for the target keyword
	 *
	 * Insert keyword and compressedContent into the keywordmergedfiles table in the form of (keyword, files)
	 */
	private static void insertMergedResult(Connection conn, String keyword, byte[] compressedContent)
			throws SQLException {
		String sql = "INSERT INTO keywordmergedfiles (keyword, files) VALUES (?, ?) "
				+ "ON DUPLICATE KEY UPDATE files = VALUES(files)";
		try (PreparedStatement ps = conn.prepareStatement(sql)) {
			ps.setString(1, keyword);
			ps.setBytes(2, compressedContent);
			ps.executeUpdate();
		}
	}

	private static void initKeywordMergedFilesTable(Connection conn) throws SQLException {
		String DelTableSQL = "DROP TABLE  IF EXISTS keywordmergedfiles;";
		String createTableSQL = "CREATE TABLE IF NOT EXISTS keywordmergedfiles (" + "keyword VARCHAR(255) NOT NULL, "
				+ "files LONGBLOB NOT NULL, " + "PRIMARY KEY (keyword)" + ")";
		try (Statement stmt = conn.createStatement()) {
			stmt.execute(DelTableSQL);
			stmt.execute(createTableSQL);
		}
	}
}