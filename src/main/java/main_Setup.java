
import myPSRCore.databaseInitializer;
import myPSRCore.mergeMail;
import pianoTools.chunkGenerator;
import pianoTools.partitionGenerator;

import javax.crypto.BadPaddingException;
import javax.crypto.IllegalBlockSizeException;
import javax.crypto.NoSuchPaddingException;
import java.io.IOException;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.sql.SQLException;

import static utils.Setting.*;

public class main_Setup {
    public static void main(String[] args) {
        try {
            databaseInitializer.processDirectory(directoryPath, batchSize, maxFileSize);
            mergeMail.merge();
            partitionGenerator.GenPartition();
            chunkGenerator.GenerateChunk();
        } catch (SQLException | InvalidKeyException | NoSuchAlgorithmException | NoSuchPaddingException |
                 IllegalBlockSizeException | BadPaddingException | IOException e) {
            throw new RuntimeException(e);
        }
    }
}
