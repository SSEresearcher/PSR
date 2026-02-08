
import utils.encryptor;
import utils.Setting;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.sql.Blob;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.crypto.BadPaddingException;
import javax.crypto.IllegalBlockSizeException;
import javax.crypto.NoSuchPaddingException;

import static utils.Setting.*;


public class main_Search {

	public static void main(String[] args) throws SQLException, InvalidKeyException, NoSuchAlgorithmException,
			NoSuchPaddingException, IllegalBlockSizeException, BadPaddingException, IOException {
		main_Search.SearchKeyword2(searchKeyword);
	}

	private static void SearchKeyword(String Searchkeyword)
			throws SQLException, InvalidKeyException, NoSuchAlgorithmException, NoSuchPaddingException,
			IllegalBlockSizeException, BadPaddingException, IOException {
		
		Connection conn = DriverManager.getConnection(Setting.JDBC_URL, Setting.DB_USER, Setting.DB_PASSWORD);
		long startTime0 = System.currentTimeMillis();
		List<String> OtherKeywords = getOtherKeywordsInChunk(conn, Searchkeyword);
		byte[] All = getXorResultByKeyword(conn, Searchkeyword);
		if (All == null)
			System.out.println("No XOR result found for keyword: " + Searchkeyword);

		List<byte[]> filesList = new ArrayList<byte[]>();
		for (String keyword : OtherKeywords) {
			filesList.add(getEncryptedFilesByKeyword(conn, keyword));
		}
		long endTime0 = System.currentTimeMillis();
		long duration0 = endTime0 - startTime0;
		System.out.println("Communication time: " + duration0 + " ms");
		
		
		long startTime1 = System.currentTimeMillis();
		byte[] Partial = null;
		for (byte[] files : filesList) {
			Partial = getXorResult(Partial, files);
		}

		byte[] answer = encryptor.decompress(encryptor.DecryptFile(encryptor.recoverOriginal(All, Partial)));
		long endTime1 = System.currentTimeMillis();

		long duration1 = endTime1 - startTime1;
		System.out.println("Computation time: " + duration1 + " ms");

		
        Path path = Paths.get(searchResultPath);
        Files.write(path, answer);
        System.out.println("The search result has been written into the file: " +searchResultPath);
	}
	
	private static void SearchKeyword2(String Searchkeyword)
	        throws SQLException, InvalidKeyException, NoSuchAlgorithmException, NoSuchPaddingException,
	        IllegalBlockSizeException, BadPaddingException, IOException {

	    Connection conn = DriverManager.getConnection(Setting.JDBC_URL, Setting.DB_USER, Setting.DB_PASSWORD);
	    long startTime0 = System.currentTimeMillis();

	    List<String> OtherKeywords = getOtherKeywordsInChunk(conn, Searchkeyword);
	    byte[] All = getXorResultByKeyword(conn, Searchkeyword);
	    if (All == null) {
	        System.out.println("No XOR result found for keyword: " + Searchkeyword + "\nThe keyword is not present in our datasets.");
	        return;
	    }

	    Map<String, byte[]> keywordFileMap = getEncryptedFilesForKeywords(conn, OtherKeywords);

	    long endTime0 = System.currentTimeMillis();
	    System.out.println("Communication time: " + (endTime0 - startTime0) + " ms");
	    long startTime1 = System.currentTimeMillis();

	    byte[] Partial = null;
	    for (String keyword : OtherKeywords) {
	        byte[] file = keywordFileMap.get(keyword);
	        Partial = getXorResult(Partial, file);
	    }

	    byte[] answer = encryptor.decompress(encryptor.DecryptFile(encryptor.recoverOriginal(All, Partial)));

	    long endTime1 = System.currentTimeMillis();
	    System.out.println("Computation time: " + (endTime1 - startTime1) + " ms");
	    Path path = Paths.get(searchResultPath);
	    Files.write(path, answer);
	    System.out.println("The search result has been written into the file: " + searchResultPath);
	}



	public static byte[] getXorResultByKeyword(Connection conn, String keyword) throws SQLException {
		String selectChunkIdQuery = "SELECT chunk_id FROM chunk_keywords WHERE keyword = ?";
		String selectXorResultQuery = "SELECT xor_result FROM chunks WHERE chunk_id = ?";

		byte[] xorResult = null;

		try (PreparedStatement psChunkId = conn.prepareStatement(selectChunkIdQuery);
				PreparedStatement psXorResult = conn.prepareStatement(selectXorResultQuery)) {
			psChunkId.setString(1, keyword);
			ResultSet chunkIdResultSet = psChunkId.executeQuery();

			if (chunkIdResultSet.next()) {
				int chunkId = chunkIdResultSet.getInt("chunk_id");

				psXorResult.setInt(1, chunkId);
				ResultSet xorResultSet = psXorResult.executeQuery();
				if (xorResultSet.next()) {
					xorResult = xorResultSet.getBytes("xor_result");
				}
			}
		}

		return xorResult;
	}

	public static List<String> getOtherKeywordsInChunk(Connection conn, String keyword) throws SQLException {
		String selectChunkIdQuery = "SELECT chunk_id FROM chunk_keywords WHERE keyword = ?";
		String selectKeywordsInChunkQuery = "SELECT keyword FROM chunk_keywords WHERE chunk_id = ?";

		List<String> otherKeywords = new ArrayList<>();

		try (PreparedStatement psChunkId = conn.prepareStatement(selectChunkIdQuery);
				PreparedStatement psKeywordsInChunk = conn.prepareStatement(selectKeywordsInChunkQuery)) {
			psChunkId.setString(1, keyword);
			ResultSet chunkIdResultSet = psChunkId.executeQuery();

			if (chunkIdResultSet.next()) {
				int chunkId = chunkIdResultSet.getInt("chunk_id");
				psKeywordsInChunk.setInt(1, chunkId);
				ResultSet keywordsResultSet = psKeywordsInChunk.executeQuery();
				while (keywordsResultSet.next()) {
					String foundKeyword = keywordsResultSet.getString("keyword");
					otherKeywords.add(foundKeyword);
				}
			}
		}
		otherKeywords.remove(keyword);
		return otherKeywords;
	}

	private static byte[] getEncryptedFilesByKeyword(Connection conn, String keyword) throws SQLException {
		String query = "SELECT files FROM KeywordMergedFiles WHERE keyword = ?";
		try (PreparedStatement ps = conn.prepareStatement(query)) {
			ps.setString(1, keyword);
			try (ResultSet rs = ps.executeQuery()) {
				if (rs.next()) {
					Blob blob = rs.getBlob("files");
					return blob.getBytes(1, (int) blob.length());
				}
			}
		}
		return null;
	}
	
	private static Map<String, byte[]> getEncryptedFilesForKeywords(Connection conn, List<String> keywords)
	        throws SQLException {
	    Map<String, byte[]> resultMap = new HashMap<>();
	    if (keywords.isEmpty()) return resultMap;

	    StringBuilder sql = new StringBuilder("SELECT keyword, files FROM KeywordMergedFiles WHERE keyword IN (");
	    for (int i = 0; i < keywords.size(); i++) {
	        sql.append("?");
	        if (i < keywords.size() - 1) sql.append(", ");
	    }
	    sql.append(")");

	    try (PreparedStatement ps = conn.prepareStatement(sql.toString())) {
	        for (int i = 0; i < keywords.size(); i++) {
	            ps.setString(i + 1, keywords.get(i));
	        }

	        try (ResultSet rs = ps.executeQuery()) {
	            while (rs.next()) {
	                String keyword = rs.getString("keyword");
	                Blob blob = rs.getBlob("files");
	                byte[] data = blob.getBytes(1, (int) blob.length());
	                resultMap.put(keyword, data);
	            }
	        }
	    }

	    return resultMap;
	}


	private static byte[] getXorResult(byte[] xorResult, byte[] files) {
		if (files != null) {
			if (xorResult == null) {
				xorResult = files;
			} else {
				xorResult = encryptor.xorWithZeroPadding(xorResult, files);
			}
		}
		return xorResult;
	}
}
