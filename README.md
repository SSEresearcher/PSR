# PSR-SSE

PSR-SSE enables secure queries to identify which emails (documents) contain the query keywords with only **single round of communication**, while hiding the access pattern, search pattern, and size pattern.

This repository contains the implementation of PSR-SSE, demonstrating that the scheme proposed in the paper can be practically implemented and deployed in real-world applications.



## 1. Overview

This section provides a detailed overview of the repository’s structure and describes the purposes of its core components.

### 1.1. Repository Structure

We now offer a detailed overview of the repository’s structure along with descriptions of the purposes of its core components.

```
PSR [Crypt]/
├── data/                # Contains generated secret keys and search result data
│   ├── searchResult.txt
│   └── secretKey.txt
├── enronDataset/        # Enron dataset containing raw email collections to be processed
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   ├── mailProcessor/     # Email processor module 
│   │   │   ├── myPSRCore/         # PSR-SSE core implementation code
│   │   │   ├── pianoTools/        # Implements partitioning operations in PIANO
│   │   │   ├── utils/             # Common utilities 
│   │   │   ├── main_Search.java   # Implements the search functionality for PSR-SSE
│   │   │   └── main_Setup.java    # Implements the PSR-SSE construction functionality
│   │   └──  resources/             # Contains project configuration files
├── pom.xml                   # Maven project configuration file
└── README.md                 # Project documentation
```

To preserve the directory structure, a `.gitkeep` file is placed in the `enronDataset/` directory. Please remember to delete this placeholder file after downloading the repository.



### 1.2. Overview of Email Processing Workflow

This section briefly explains how raw emails are processed in our project, including keyword extraction, inverted index generation, encryption, and "merge" operations. 

The following describes **the email processing workflow**, as well as information about **the database tables** utilized during the processing procedure, in our scheme:

1. All raw email files to be processed should first be placed in the `enronDataset/` directory, with subdirectories structured arbitrarily.

2. Extract keywords from all emails in `enronDataset/`, and store the mapping of `keyword,document identifier` in the `keyword_email` table of the database (i.e., build the inverted index):

   ```mysql
   mysql> SHOW COLUMNS FROM keyword_email;
   +---------+--------------+------+-----+---------+-------+
   | Field   | Type         | Null | Key | Default | Extra |
   +---------+--------------+------+-----+---------+-------+
   | keyword | varchar(255) | NO   | PRI | NULL    |       |
   | file_id | varchar(255) | NO   | PRI | NULL    |       |
   +---------+--------------+------+-----+---------+-------+
   ```

3. Encrypt all emails in `enronDataset/` and store the ciphertext in the `emaildatasets` table:

   ```mysql
   mysql> SHOW COLUMNS FROM emaildatasets;
   +--------------+--------------+------+-----+---------+-------+
   | Field        | Type         | Null | Key | Default | Extra |
   +--------------+--------------+------+-----+---------+-------+
   | file_id      | varchar(255) | NO   | PRI | NULL    |       |
   | file_content | mediumblob   | YES  |     | NULL    |       |
   +--------------+--------------+------+-----+---------+-------+
   ```

4. Decrypt all encrypted documents corresponding to a single keyword one by one, merge them into a single merged file, then compress and re-encrypt the merged file, and store it in the `keywordmergedfiles` table:

   ```mysql
   mysql> SHOW COLUMNS FROM keywordmergedfiles;
   +---------+--------------+------+-----+---------+-------+
   | Field   | Type         | Null | Key | Default | Extra |
   +---------+--------------+------+-----+---------+-------+
   | keyword | varchar(255) | NO   | PRI | NULL    |       |
   | files   | longblob     | NO   |     | NULL    |       |
   +---------+--------------+------+-----+---------+-------+
   ```

5. Partition the `keywordmergedfiles` table and record the partitioning results in the `keyword_partition`table:

   ```mysql
   mysql> SHOW COLUMNS FROM keyword_partition;
   +-----------+--------------+------+-----+---------+-------+
   | Field     | Type         | Null | Key | Default | Extra |
   +-----------+--------------+------+-----+---------+-------+
   | keyword   | varchar(255) | NO   | PRI | NULL    |       |
   | partition | int          | NO   |     | NULL    |       |
   +-----------+--------------+------+-----+---------+-------+
   ```

6. Select one keyword from each partition to generate a chunk, and record the mapping relationship in the `chunk_keywords` table:

   ```mysql
   mysql> SHOW COLUMNS FROM chunk_keywords;
   +----------+--------------+------+-----+---------+-------+
   | Field    | Type         | Null | Key | Default | Extra |
   +----------+--------------+------+-----+---------+-------+
   | chunk_id | int          | NO   | PRI | NULL    |       |
   | keyword  | varchar(255) | NO   | PRI | NULL    |       |
   +----------+--------------+------+-----+---------+-------+
   ```

7. Finally, perform the XOR operation on the merged files corresponding to all keywords in a chunk, and store the calculation results in the `chunks` table:

   ```mysql
   mysql> SHOW COLUMNS FROM chunks;
   +------------+----------+------+-----+---------+----------------+
   | Field      | Type     | Null | Key | Default | Extra          |
   +------------+----------+------+-----+---------+----------------+
   | chunk_id   | int      | NO   | PRI | NULL    | auto_increment |
   | xor_result | longblob | NO   |     | NULL    |                |
   +------------+----------+------+-----+---------+----------------+
   ```

At this point, email processing is complete, which generates 6 tables in the database as follows:

```mysql
mysql> show tables;
+--------------------+
| Tables_in_mypiano  |
+--------------------+
| chunk_keywords     |
| chunks             |
| emaildatasets      |
| keyword_email      |
| keyword_partition  |
| keywordmergedfiles |
+--------------------+
```



### 1.3 Ethical concerns

We perform our experiments on the Enron email corpus, which contains real email exchanges between Enron employees. This dataset is used solely for the performance evaluation of PSR-SSE in realistic workload settings, with no intent to violate the privacy of any individuals mentioned in the email content. We hereby urge all users of the dataset to respect the privacy of those concerned.



## 2. Getting Started

This section presents step-by-step instructions for constructing the experimental dataset, as well as for building, configuring and executing the PSR-SSE project from its source code.



### 2.1. Prerequisites

To build and run this project successfully, confirm that the following tools (and their required versions) are properly installed:

- [Java JDK 17 ](https://www.oracle.com/java/technologies/javase/jdk17-archive-downloads.html)
- [Mysql: 8.0.43](https://dev.mysql.com/downloads/mysql/8.0.html#downloads)
- [Maven 3.8.9](https://archive.apache.org/dist/maven/maven-3/3.8.9/binaries/)

After installing all required tools, run the following commands to verify each component is correctly installed and accessible from the command line:

- `java -version` java version "17.0.12" 2024-07-16 LTS Java(TM) SE Runtime Environment
- `mysql> status;` mysql  Ver 8.0.43 for Win64 on x86_64 (MySQL Community Server - GPL)
- `mvn -v` Apache Maven 3.8.9 Java version: 17.0.12, vendor: Oracle Corporation



### 2.2. Preparing the Dataset and MySQL Database

**Preparing the Dataset: **

Raw email data can be downloaded from the [Enron Email Dataset](https://www.cs.cmu.edu/~enron/). After downloading, unzip the package and place the email files to be processed in the `enronDataset/` directory.

The resulting directory structure should be as follows:

```
├── enronDataset/
│   ├── maildir
│   │   ├── allen-p
│   │   ├── ......
```

> [!NOTE]
>
> 1. All email files placed in this directory are treated as the raw data to be processed.
> 2. You may organize the collection of emails to be processed within the this directory in arbitrary nested directory structures.



**Preparing MySQL Database: **

MySQL is required for the implementation of our scheme. 

You are advised to create an account with the username `root` and password `root`. 

```mysql
# Log in to MySQL
mysql -u root -p
# Enter the password when prompted: root
```

All the database tables mentioned above are automatically generated during the execution of the project and do not require manual creation. However, the database we utilize requires the prior creation of the psr database using the following command:

```mysql
# Create the database
mysql> CREATE DATABASE IF NOT EXISTS psr
       DEFAULT CHARACTER SET utf8mb4
       DEFAULT COLLATE utf8mb4_unicode_ci;
```

> [!IMPORTANT]
>
> You must ensure the `psr` database is created beforehand before moving on to the next steps.
>
> You can use a custom username, password, or database name; however, you need to modify the relevant `user`, `password`, and `database name` parameters in the `resources/config.properties` file to match your custom settings.

```properties
# Modify the following parameters to align with your configuration settings
jdbc.url=jdbc:mysql://localhost:3306/psr?useUnicode=true&characterEncoding=UTF-8&useSSL=false
db.user=root
db.password=root
```




### 2.3. Project Setup

1. Open a terminal and navigate to the `PSR` directory, then run the command:

   ```cmd
   mvn clean package
   ```

    This command will: 

   - Clean any previous builds
   - Compile the source code
   - Package the code along with all dependencies into a runnable JAR file

   After a successful build, you should see output like: `[INFO] BUILD SUCCESS`

   All build results are output to the `target/` directory.

2. The compiled JAR file will be located at: `target/PSR-0.0.1-SNAPSHOT-jar-with-dependencies.jar`



### 2.3. Customizing  Construction via Config File
You can customize the construction parameters (e.g., dataset path, database connection info) by modifying the configuration file at `src/main/resources/config.properties`. Key configurable parameters include:

```properties
# batchSize
# The number of emails processed in one batch.
# You can adjust this value according to your machine's performance parameters such as memory, CPU, etc.
batchSize = 1000

# Unit: Bytes (B). Defines the upper limit of the email size.
# Indicates ignoring emails in the Enron dataset that are larger than maxFileSize,
# which are usually advertisements or meaningless emails.
maxFileSize = 512000

# File size threshold (4MB = 4 * 1024 * 1024 Bytes), unit: Bytes (B)
# fileSizeThreshold represents the upper size limit of encrypted merged files in the "size group".
# You can modify the threshold to control the scope of the "size group";
fileSizeThreshold=4194304

# Search keyword
# You can modify the keyword to be queried,
# but ensure that the keyword exists in the chunk_keywords table first.
searchKeyword=ethics
```




### 2.4. Project Execution

Before running the project, you can configure the dataset and bucket capacity by modifying the following parameters in `src/main/resources/config.properties`.

Now, we proceed with the formal construction and query of our PSR-SSE.

**step1: Generate the Secret Key**

Open a terminal and run the following command:

```cmd
java -cp target/PSR-0.0.1-SNAPSHOT-jar-with-dependencies.jar utils.secretKeyGenerator
```

The following output indicates the secret key has been created successfully and stored in `data/secretKey.txt` :
> The security key has been stored in the target path: data\searchResult.txt



**step2： Construct Auxiliary Information for Subsequent Queries**

Run the following command in the terminal:

```cmd
java -cp target/PSR-0.0.1-SNAPSHOT-jar-with-dependencies.jar main_Setup
```

This step will generate extensive output to clarify the email dataset processing workflow. If the following message appears at the end, the setup phase is successful:

> ”Auxiliary query information has been saved in the chunks table in database“ 

You can further verify the intermediate data generated during setup by checking the database tables.



**step3: Execute Keyword Search Query**

The query keyword is configured as a parameter in `config.properties`. For accuracy, confirm the keyword exists in the dataset before modification to ensure meaningful search results.

Run the following command in the terminal:

```cmd
java -cp target/PSR-0.0.1-SNAPSHOT-jar-with-dependencies.jar main_Search
```

If the following message is displayed, the search results have been written to `data/searchResult.txt`:

> The search result has been written into the file: data\searchResult.txt



## 3. Experimental Results

Search results are output to the file `data/searchResult.txt`, while intermediate data generated during the process and the final auxiliary query information are all stored in the `psr` database. 

```
mysql> use psr;
Database changed
mysql> show tables;
+--------------------+
| Tables_in_psr      |
+--------------------+
| chunk_keywords     |
| chunks             |
| emaildatasets      |
| keyword_email      |
| keyword_partition  |
| keywordmergedfiles |
+--------------------+
```

Since encrypted email content is stored in the `keyword_email` and `chunks` tables, we recommend using a database visualization tool (e.g., Navicat Premium 17) to facilitate more intuitive access to and analysis of the data within the `psr` database.



Within the aforementioned database, the `chunks` table constitutes the primary source of storage overhead on the client side, while the `keyword_email` table is the main source of storage overhead on the server side. You may measure the size of these two tables to quantify the storage overhead of our scheme.

Additionally, the computational time overhead and communication time overhead required to execute a single keyword query will be printed to the terminal when the `main_Search` class is executed, as shown below:

```cmd
...\PSR>java -cp target/PSR-0.0.1-SNAPSHOT-jar-with-dependencies.jar main_Search
Communication time: 97 ms
Computation time: 158 ms
The search result has been written into the file: data\searchResult.txt
```