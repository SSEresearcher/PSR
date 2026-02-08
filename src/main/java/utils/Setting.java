package utils;


public class Setting {
	public static final String JDBC_URL = configReader.getString("jdbc.url");
	public static final String DB_USER = configReader.getString("db.user");
	public static final String DB_PASSWORD = configReader.getString("db.password");
	public static final String secretKeyPath = configReader.getString("secretKeyPath");
	public static final String searchResultPath = configReader.getString("searchResultPath");
	public static final String directoryPath = configReader.getString("directoryPath");
	public static final int fileSizeThreshold = configReader.getInt("fileSizeThreshold");
	public static final String searchKeyword = configReader.getString("searchKeyword");
	public static final int batchSize = configReader.getInt("batchSize");
	public static final int maxFileSize = configReader.getInt("maxFileSize");
}
