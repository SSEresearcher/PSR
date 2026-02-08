package myPSRCore;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.crypto.BadPaddingException;
import javax.crypto.IllegalBlockSizeException;
import javax.crypto.NoSuchPaddingException;

import utils.encryptor;
import mailProcessor.emailCleaner;
import mailProcessor.keywordExtractor;
import mailProcessor.stopWords;
import mailProcessor.TFCalculator;
import mailProcessor.textTokenizer;
import utils.Setting;


public class databaseInitializer {

	public static void main(String[] args) throws InvalidKeyException, NoSuchAlgorithmException, NoSuchPaddingException, IllegalBlockSizeException, BadPaddingException, SQLException, IOException {
		databaseInitializer.processDirectory(Setting.directoryPath, 1000, 51200);
	}

	/**
	 * @param path          Path to the dataset directory
	 * @param batchSize     Process emails in batches, each batch contains batchSize emails
	 * @param maxFileSize   Ignore oversized emails (emails larger than maxFileSize will not be processed)
	 *
	 * Collect and process all emails in the directory pointed by path in batches
	 */
	public static void processDirectory(String path, int batchSize, int maxFileSize)
			throws SQLException, InvalidKeyException, NoSuchAlgorithmException, NoSuchPaddingException,
			IllegalBlockSizeException, BadPaddingException, IOException {
		File dir = new File(path);
		if (dir.exists() && dir.isDirectory()) {
			List<File> filesToProcess = new ArrayList<>();
			collectFiles(dir, filesToProcess, maxFileSize);
			processFilesInBatches(filesToProcess, batchSize);
		} else {
			System.out.println("The specified path is not a valid directory!");
		}
	}

	/**
	 * @param dir
	 * @param filesToProcess
	 * @param maxFileSize
	 *
	 * Collect all emails in the directory pointed by dir into the filesToProcess list
	 */
	private static void collectFiles(File dir, List<File> filesToProcess, int maxFileSize) {
		File[] files = dir.listFiles();		// List all entries (specific emails or subdirectories) in the dir directory as File objects

		if (files != null) {
			for (File file : files) {
				if (file.isDirectory()) {
					collectFiles(file, filesToProcess, maxFileSize);
				} else {
					if (file.length() < maxFileSize) {
						filesToProcess.add(file);
						System.out.println("Collected file: " + file.getAbsolutePath());
					}
				}
			}
		}
	}

	/**
	 *
	 * @param files
	 * @param batchSize
	 * First create two empty tables in the database: emaildatasets, keyword_email
	 * Process all collected emails in batches, and update the processing results to the above tables
	 */
	private static void processFilesInBatches(List<File> files, int batchSize)
			throws SQLException, InvalidKeyException, NoSuchAlgorithmException, NoSuchPaddingException,
			IllegalBlockSizeException, BadPaddingException, IOException {
		int offset = 0;

		Connection connection = DriverManager.getConnection(Setting.JDBC_URL, Setting.DB_USER, Setting.DB_PASSWORD);
		initEmailDatasets(connection);	// Create empty table emaildatasets in the database
		InitKeyword_EMAIL(connection);	// Create empty table keyword_email in the database

		while (offset < files.size()) {
			// Process in batches, each batch contains batchSize emails
			int end = Math.min(offset + batchSize, files.size());
			List<File> batchFiles = files.subList(offset, end);
			ProcessBachFiles(batchFiles, connection);	// Process this batch of emails
			offset = end;
			System.out.println("Written " + end + " encrypted files to the database");
		}
	}

	/**
	 * @param batchFiles	A batch of emails
	 * @param connection	Database connection
	 * For each batch of emails, perform the following processing:
	 * 	1. Extract keywords from emails and generate mappings of (keyword, document identifier)
	 * 	2. Encrypt the emails
	 * 	3. Save the above two contents in the corresponding tables in the database
	 */
	private static void ProcessBachFiles(List<File> batchFiles, Connection connection)
			throws SQLException, InvalidKeyException, NoSuchAlgorithmException, NoSuchPaddingException,
			IllegalBlockSizeException, BadPaddingException, IOException {
		for (File file : batchFiles) {
			String fileId = UUID.randomUUID().toString();	// Generate a random UUID for the email
			byte[] fileContent = readFileContent(file);		// Read email content
			extractAndSaveKeywordsFromEmail(fileId, new String(fileContent), connection);	// Extract keywords from emails and store the mapping between emails and keywords
			saveEmail(fileId, fileContent, connection);	// Store the content of encrypted emails
		}

	}

	private static void extractAndSaveKeywordsFromEmail(String fileId, String emailContent, Connection connection)
			throws SQLException {
		String cleanedEmail = emailCleaner.cleanEmailContent(new String(emailContent));
		List<String> tokens = textTokenizer.tokenize(cleanedEmail);
		List<String> filteredTokens = stopWords.removeStopWords(tokens);
		Map<String, Integer> tfMap = TFCalculator.calculateTF(filteredTokens);
		List<String> topKeywords = keywordExtractor.extractKeywords(tfMap, 8);

		// Save the mapping of (keyword, document identifier) to the database
		for (String keyword : topKeywords) {
			updateKeywordEMAIL(fileId, keyword, connection);
		}
		System.out.println("Email UUID: " + fileId + "   Extracted keywords: " + topKeywords);
	}

	/**
	 * @param fileId
	 * @param keyword
	 * Store the mapping of keyword and fileID (i.e., document identifier) into the keyword_email table
	 */
	public static void updateKeywordEMAIL(String fileId, String keyword, Connection connection) throws SQLException {
		String query = "INSERT INTO keyword_email (keyword, file_id) VALUES (?, ?)";
		PreparedStatement preparedStatement = connection.prepareStatement(query);
		preparedStatement.setString(1, keyword);
		preparedStatement.setString(2, fileId);

		preparedStatement.executeUpdate();
	}

	/**
	 * @param fileId
	 * @param emailContent
	 *
	 * Store email identifier and encrypted email content in the format of (fileID, filecontent)
	 */
	private static void saveEmail(String fileId, byte[] emailContent, Connection connection)
			throws SQLException, InvalidKeyException, NoSuchAlgorithmException, NoSuchPaddingException,
			IllegalBlockSizeException, BadPaddingException, IOException {
		String query = "INSERT INTO emaildatasets (file_id, file_content) VALUES (?, ?)";
		PreparedStatement preparedStatement = connection.prepareStatement(query);
		byte[] EncryptedfileContent = encryptor.EncryptFile(emailContent);
		if (emailContent != null) {
			preparedStatement.setString(1, fileId);
			preparedStatement.setBytes(2, EncryptedfileContent);
			preparedStatement.addBatch();
		}
		preparedStatement.executeBatch();
	}

	/**
	 * @param file
	 * @return	Return file content in byte[] format
	 */
	private static byte[] readFileContent(File file) {
		try {
			return Files.readAllBytes(file.toPath()); // Read file and return byte array
		} catch (IOException e) {
			e.printStackTrace();
			return null;
		}
	}

	private static void initEmailDatasets(Connection connection) throws SQLException {
		String createTableSQL = "CREATE TABLE IF NOT EXISTS emaildatasets (" + "file_id VARCHAR(255) NOT NULL, "
				+ "file_content MEDIUMBLOB, " + "PRIMARY KEY (file_id));";
		String DelTableSQL = "DROP TABLE IF EXISTS emaildatasets;";

		Statement statement = connection.createStatement();
		statement.executeUpdate(DelTableSQL);
		statement.executeUpdate(createTableSQL);
	}

	public static void InitKeyword_EMAIL(Connection connection) throws SQLException {
		String DelTableSQL = "DROP TABLE IF EXISTS keyword_email;";

		String createTableSQL = "CREATE TABLE IF NOT EXISTS keyword_email (" +
				"keyword VARCHAR(255) NOT NULL, " +
				"file_id VARCHAR(255) NOT NULL, " +
				"PRIMARY KEY (keyword, file_id));";

		Statement statement = connection.createStatement();
		statement.executeUpdate(DelTableSQL);
		statement.executeUpdate(createTableSQL);
	}

}