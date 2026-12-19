import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public class StreamingLogFilter {
    public static int filterByKeyword(Path source, Path target, String
        keyword) throws IOException {
        if (source == null || target == null || keyword == null) throw new NullPointerException();
        if (target.getParent() != null) Files.createDirectories(target.getParent());
        int lineNum = 0;
        int errNum = 0;
        try (BufferedReader in = Files.newBufferedReader(source, StandardCharsets.UTF_8);
             BufferedWriter out = Files.newBufferedWriter(target, StandardCharsets.UTF_8)) {
            String line;
            while ((line = in.readLine()) != null) {
                lineNum++;
                if (line.contains(keyword)) {
                    out.write("Строка " + lineNum + ": " + line + "\n");
                    errNum++;
                }
            }
        }
        return errNum;
    }
    
    public static void main(String[] args) throws IOException {
        Path src = Path.of("app.log");
        Path dst = Path.of("filtered", "errors.log");
        Files.writeString(src, """
            10:00 INFO Старт сервера
            10:01 ERROR Ошибка подключения к БД
            10:02 INFO Запрос выполнен
            10:03 ERROR Таймаут ответа
            """, StandardCharsets.UTF_8);
        
        int count = filterByKeyword(src, dst, "ERROR");
        System.out.println("Найдено строк: " + count);
    }
}