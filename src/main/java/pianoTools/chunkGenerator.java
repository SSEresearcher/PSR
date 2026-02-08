package pianoTools;

import utils.encryptor;
import utils.Setting;

import java.sql.Blob;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class chunkGenerator {

	public static void main(String[] args) throws SQLException {
		chunkGenerator.GenerateChunk();
	}

	public static void GenerateChunk() throws SQLException {
		Connection conn = DriverManager.getConnection(Setting.JDBC_URL, Setting.DB_USER, Setting.DB_PASSWORD);
		initChunkTable(conn);

		// Divide m keywords into sqrt(m) partitions and save the mapping relationship,
		// then select one keyword from each partition to form a chunk (containing sqrt(m) keywords),
		// generating a total of sqrt(m) chunks
		Map<Integer, List<String>> PartitionKeywordsMap = getPartitionKeywordsMap(conn);
		List<List<String>> chunks = getChunks(PartitionKeywordsMap);


		int i = 1;
		for (List<String> chunk : chunks) {
			// Perform XOR operation on the encrypted merged files corresponding to all keywords in a chunk
			byte[] xorResult = null;
			for (String keyword : chunk) {
				byte[] files = getEncryptedFilesByKeyword(conn, keyword);
				xorResult = getXorResult(xorResult, files);
			}
			insertChunk(conn, chunk, xorResult);
		}
		System.out.println("Auxiliary query information has been saved in the chunks table in database");
	}

	// Generate the mapping from partition to keywords (i.e., which keywords are included in the partition)
	public static Map<Integer, List<String>> getPartitionKeywordsMap(Connection conn) throws SQLException {
		// Step 1: Query the list of keys for all partitions
		String query = "SELECT `partition`, keyword FROM keyword_partition";
		Statement stmt = conn.createStatement();
		ResultSet rs = stmt.executeQuery(query);

		// Step 2: Group the results by partition
		Map<Integer, List<String>> partitionMap = new HashMap<>();
		while (rs.next()) {
			int partition = rs.getInt("partition");
			String keyword = rs.getString("keyword");

			partitionMap.computeIfAbsent(partition, k -> new ArrayList<>()).add(keyword);
		}
		return partitionMap;
	}


	public static List<List<String>> getChunks(Map<Integer, List<String>> partitionKeywordsMap) {
		List<List<String>> chunks = new ArrayList<>();
		int sqrtM = (int) (partitionKeywordsMap.size());
		for (int i = 0; i < sqrtM; i++) {
			// Select one keyword from each partition and insert it into the chunk
			List<String> chunk = new ArrayList<>();
			for (int partition : partitionKeywordsMap.keySet()) {
				List<String> keywords = partitionKeywordsMap.get(partition);
				if (!keywords.isEmpty()) {
					chunk.add(keywords.get(i % keywords.size())); // Take cyclic keywords to ensure no duplicates
				}
			}

			while (chunk.size() < sqrtM) {
				for (int partition : partitionKeywordsMap.keySet()) {
					List<String> keywords = partitionKeywordsMap.get(partition);
					for (String keyword : keywords) {
						if (!chunk.contains(keyword)) {
							chunk.add(keyword);
						}
						if (chunk.size() == sqrtM) {
							break;
						}
					}
					if (chunk.size() == sqrtM) {
						break;
					}
				}
			}
			chunks.add(chunk);
		}
		return chunks;
	}

	// Get the encrypted merged file corresponding to the keyword
	private static byte[] getEncryptedFilesByKeyword(Connection conn, String keyword) throws SQLException {
		String query = "SELECT files FROM keywordmergedfiles WHERE keyword = ?";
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

	// Save the calculation results in the chunks table and record the mapping relationship between chunk and keyword
	public static void insertChunk(Connection conn, List<String> keywords, byte[] xorResult) throws SQLException {
		String insertChunkQuery = "INSERT INTO chunks (xor_result) VALUES ( ?)";
		String insertChunkKeywordsQuery = "INSERT INTO chunk_keywords (chunk_id, keyword) VALUES (?, ?)";

		try (PreparedStatement psChunk = conn.prepareStatement(insertChunkQuery, Statement.RETURN_GENERATED_KEYS);
			 PreparedStatement psKeyword = conn.prepareStatement(insertChunkKeywordsQuery)) {

			psChunk.setBytes(1, xorResult);
			psChunk.executeUpdate();

			ResultSet generatedKeys = psChunk.getGeneratedKeys();
			int chunkId = -1;
			if (generatedKeys.next()) {
				chunkId = generatedKeys.getInt(1); // Get the automatically generated chunk_id
			}

			// Insert each keyword into the chunk_keywords table
			for (String keyword : keywords) {
				psKeyword.setInt(1, chunkId); // Set chunk_id
				psKeyword.setString(2, keyword); // Set keyword
				psKeyword.addBatch(); // Batch insert
			}

			// Execute batch insert
			psKeyword.executeBatch();
		}
	}

	private static void initChunkTable(Connection conn) throws SQLException {
		ClearChunkTable(conn);
		InitChunkTable(conn);
	}

	private static void ClearChunkTable(Connection conn) throws SQLException {
		String delQuery1 = "DROP TABLE IF EXISTS chunk_keywords;";
		String delQuery2 = "DROP TABLE IF EXISTS chunks;";
		try (Statement stmt = conn.createStatement()) {
			stmt.executeUpdate(delQuery1);
			stmt.executeUpdate(delQuery2);
		}
	}

	public static void InitChunkTable(Connection conn) throws SQLException {
		String createQuery2 = """
				    CREATE TABLE chunk_keywords (
				        chunk_id INT NOT NULL,
				        keyword VARCHAR(255) NOT NULL,
				        PRIMARY KEY (chunk_id, keyword),
				        FOREIGN KEY (chunk_id) REFERENCES chunks(chunk_id)
				    );
				""";
		String createQuery1 = """
				    CREATE TABLE IF NOT EXISTS chunks (
				        chunk_id INT NOT NULL AUTO_INCREMENT,
				        xor_result LONGBLOB NOT NULL,   -- Store the XORed file content
				        PRIMARY KEY (chunk_id)
				    );
				""";

		try (Statement stmt = conn.createStatement()) {
			stmt.executeUpdate(createQuery1);
			stmt.executeUpdate(createQuery2);
		}
	}

}