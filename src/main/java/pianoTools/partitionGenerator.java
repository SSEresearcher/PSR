package pianoTools;

import utils.Setting;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class partitionGenerator {
	public static void main(String[] args) throws SQLException {
		partitionGenerator.GenPartition();
	}

	public static void GenPartition( ) throws SQLException {
		Connection con = DriverManager.getConnection(Setting.JDBC_URL, Setting.DB_USER, Setting.DB_PASSWORD);
		initPartitionTable(con);
		constructPartition(con);
	}

	private static void initPartitionTable(Connection conn) throws SQLException {
		String delQuery = "DROP TABLE IF EXISTS keyword_partition;";
		String createQuery = """
				    CREATE TABLE keyword_partition (
				        keyword VARCHAR(255) NOT NULL,
				        `partition` INT NOT NULL,
				        PRIMARY KEY (keyword)
				    )
				""";
		try (Statement stmt = conn.createStatement()) {
			stmt.executeUpdate(delQuery);
			stmt.executeUpdate(createQuery);
		}
	}

	/**
	 * Divide all keywords into sqrt(m) partitions,
	 * And record the mapping relationship between keywords and partitions in the keyword_partition table
	 */
	public static void constructPartition(Connection conn ) throws SQLException {
		List<String> keywords = getAllKeywords(conn);
		int sqrtM = (int) Math.ceil(Math.sqrt(keywords.size()));

		String insertSQL = "INSERT INTO keyword_partition (keyword, `partition`) VALUES (?, ?)";
		try (PreparedStatement ps = conn.prepareStatement(insertSQL)) {
			for (int i = 0; i < keywords.size(); i++) {
				ps.setString(1, keywords.get(i));
				ps.setInt(2, i / sqrtM); // Simulate FLOOR((rn - 1)/CEIL(SQRT(total)))
				ps.addBatch();
			}
			ps.executeBatch();
		}

		System.out.println("Divided " + keywords.size() + " keywords into " + sqrtM + " partitions.");
	}

	private static List<String> getAllKeywords(Connection conn) throws SQLException {
		String sizeThreshold = Integer.toString(Setting.fileSizeThreshold);
		List<String> keywords = new ArrayList<>();
		String sql = "SELECT keyword \r\n"
				+ "FROM keywordmergedfiles \r\n"
				+ "WHERE OCTET_LENGTH(files) < (" + sizeThreshold +")\r\n";
		try (Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {
			while (rs.next()) {
				keywords.add(rs.getString("keyword"));
			}
		}
		return keywords;
	}

}