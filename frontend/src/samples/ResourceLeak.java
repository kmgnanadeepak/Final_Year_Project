import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;

public class ResourceLeak {
    public String firstLine(String path) throws IOException {
        BufferedReader reader = new BufferedReader(new FileReader(path));
        String line = reader.readLine();
        return line;
    }

    public int countLines(String path) throws IOException {
        int count = 0;
        BufferedReader reader = new BufferedReader(new FileReader(path));
        while (reader.readLine() != null) {
            count++;
        }
        reader.close();
        return count;
    }

    public static void main(String[] args) throws IOException {
        ResourceLeak leak = new ResourceLeak();
        System.out.println(leak.firstLine("data.txt"));
    }
}
