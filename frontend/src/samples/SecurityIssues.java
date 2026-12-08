import java.io.File;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class SecurityIssues {
    private static final String DB_PASSWORD = "SuperSecret123";

    public ResultSet findUser(Connection connection, String name) throws SQLException {
        Statement statement = connection.createStatement();
        return statement.executeQuery("SELECT * FROM users WHERE name = '" + name + "'");
    }

    public File openUpload(String fileName) {
        return new File("/var/uploads/" + fileName);
    }

    public String password() {
        return DB_PASSWORD;
    }

    public static void main(String[] args) {
        System.out.println(new SecurityIssues().password().length());
    }
}
