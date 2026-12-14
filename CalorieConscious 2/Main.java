import com.sun.net.httpserver.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.sql.*;
import java.time.LocalDate;
import java.util.*;
import java.io.*;

public class Main {
    static final String DB = "jdbc:sqlite:food.db";
    static Connection connect() throws SQLException {
        Connection c = DriverManager.getConnection(DB);
        try (Statement s = c.createStatement()) { s.execute("PRAGMA foreign_keys = ON"); }
        return c;
    }
    static void setup() throws Exception {
        try (Connection c = connect(); Statement s = c.createStatement()) {
            for (String sql : Files.readString(Path.of("schema.sql")).split(";")) {
                if (!sql.isBlank()) s.execute(sql);
            }
            boolean found = false;
            try (ResultSet r = s.executeQuery("PRAGMA table_info(food)")) {
                while (r.next()) if (r.getString("name").equals("category_id")) found = true;
            }
            if (!found) s.execute("ALTER TABLE food ADD COLUMN category_id INTEGER REFERENCES categories(category_id)");
            s.executeUpdate("UPDATE food SET category_id = 1 WHERE category_id IS NULL");
        }
    }
    public static void main(String[] args) throws Exception {
        setup();
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 8080), 0);
        server.createContext("/", Main::show);
        server.createContext("/style.css", e -> asset(e, "style.css", "text/css"));
        server.createContext("/script.js", e -> asset(e, "script.js", "text/javascript"));
        for (String path : List.of("/add", "/edit", "/delete", "/clear")) server.createContext(path, Main::change);
        server.start();
        System.out.println("Open http://localhost:8080");
    }
    static Map<String,String> fields(String data) {
        Map<String,String> map = new HashMap<>();
        if (data != null) for (String pair : data.split("&")) {
            String[] p = pair.split("=", 2);
            if (p.length == 2) map.put(URLDecoder.decode(p[0], StandardCharsets.UTF_8), URLDecoder.decode(p[1], StandardCharsets.UTF_8));
        }
        return map;
    }
    static String escape(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&#39;");
    }
    static void send(HttpExchange e, int status, String type, String text) throws IOException {
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        e.getResponseHeaders().set("Content-Type", type + "; charset=UTF-8");
        e.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
        e.sendResponseHeaders(status, bytes.length);
        try (OutputStream out = e.getResponseBody()) { out.write(bytes); }
    }
    static void asset(HttpExchange e, String file, String type) throws IOException {
        send(e, 200, type, Files.readString(Path.of(file)));
    }
    static void show(HttpExchange e) throws IOException {
        if (!e.getRequestURI().getPath().equals("/")) { send(e,404,"text/plain","Not found"); return; }
        try {
            Map<String,String> f = fields(e.getRequestURI().getRawQuery());
            String date = LocalDate.parse(f.getOrDefault("date", LocalDate.now().toString())).toString();
            StringBuilder rows = new StringBuilder(), options = new StringBuilder();
            long total = 0;
            try (Connection c = connect()) {
                try (Statement s = c.createStatement(); ResultSet r = s.executeQuery("SELECT * FROM categories ORDER BY category_id")) {
                    while (r.next()) options.append("<option value='" + r.getInt("category_id") + "'>" + escape(r.getString("category_name")) + "</option>");
                }
                String sql = "SELECT food.id, food.name, food.calories, food.category_id, categories.category_name FROM food JOIN categories ON food.category_id = categories.category_id WHERE food.date = ? ORDER BY food.id";
                try (PreparedStatement p = c.prepareStatement(sql)) {
                    p.setString(1,date);
                    try (ResultSet r = p.executeQuery()) {
                        while (r.next()) {
                            int id = r.getInt("id"), cal = r.getInt("calories"), cat = r.getInt("category_id");
                            String name = escape(r.getString("name"));
                            rows.append("<tr><td>"+name+"</td><td>"+escape(r.getString("category_name"))+"</td><td>"+cal+"</td><td><button type='button' class='edit' data-id='"+id+"' data-name='"+name+"' data-calories='"+cal+"' data-category='"+cat+"' aria-label='Edit "+name+"'>Edit</button> <form action='/delete' method='post' class='confirm' data-message='Delete this record?'><input type='hidden' name='id' value='"+id+"'><input type='hidden' name='date' value='"+date+"'><button class='danger' aria-label='Delete "+name+"'>Delete</button></form></td></tr>");
                        }
                    }
                }
                try (PreparedStatement p = c.prepareStatement("SELECT COALESCE(SUM(calories),0) FROM food WHERE date=?")) {
                    p.setString(1,date); try (ResultSet r = p.executeQuery()) { if(r.next()) total=r.getLong(1); }
                }
            }
            if (rows.length()==0) rows.append("<tr><td colspan='4'>No food entries for this date.</td></tr>");
            String message = switch(f.getOrDefault("status","")) { case "add" -> "Food added."; case "edit" -> "Changes saved."; case "delete" -> "Record deleted."; case "clear" -> "Records cleared for selected date."; default -> ""; };
            String html = Files.readString(Path.of("index.html")).replace("{{DATE}}",date).replace("{{MESSAGE}}",message).replace("{{OPTIONS}}",options.toString()).replace("{{TOTAL}}",Long.toString(total)).replace("{{ROWS}}",rows.toString());
            send(e,200,"text/html",html);
        } catch (RuntimeException ex) { send(e,400,"text/html","Invalid date. <a href='/'>Return</a>"); }
        catch (SQLException ex) { send(e,500,"text/plain","Database error."); }
    }
    static void change(HttpExchange e) throws IOException {
        if (!e.getRequestMethod().equals("POST")) { send(e,405,"text/plain","Use the food form."); return; }
        try {
            Map<String,String> f = fields(new String(e.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            String date = LocalDate.parse(f.get("date")).toString();
            String action = e.getRequestURI().getPath().substring(1);
            try (Connection c = connect()) {
                if (action.equals("add") || action.equals("edit")) {
                    String name = f.get("name").trim();
                    int cal = Integer.parseInt(f.get("calories")), cat = Integer.parseInt(f.get("category"));
                    if (name.isEmpty() || name.length()>200 || cal<0 || cat<1 || cat>6) throw new IllegalArgumentException();
                    String sql = action.equals("add") ? "INSERT INTO food(date,name,calories,category_id) VALUES(?,?,?,?)" : "UPDATE food SET date=?,name=?,calories=?,category_id=? WHERE id=? AND date=?";
                    try (PreparedStatement p = c.prepareStatement(sql)) {
                        p.setString(1,date); p.setString(2,name); p.setInt(3,cal); p.setInt(4,cat);
                        if(action.equals("edit")) { p.setInt(5,Integer.parseInt(f.get("id"))); p.setString(6,date); }
                        if(p.executeUpdate()==0) throw new IllegalArgumentException();
                    }
                } else if(action.equals("delete") || action.equals("clear")) {
                    try (PreparedStatement p = c.prepareStatement(action.equals("delete") ? "DELETE FROM food WHERE date=? AND id=?" : "DELETE FROM food WHERE date=?")) {
                        p.setString(1,date); if(action.equals("delete")) p.setInt(2,Integer.parseInt(f.get("id"))); p.executeUpdate();
                    }
                } else throw new IllegalArgumentException();
            }
            e.getResponseHeaders().set("Location","/?date="+date+"&status="+action); e.sendResponseHeaders(303,-1); e.close();
        } catch (RuntimeException ex) { send(e,400,"text/html","Invalid entry. <a href='/'>Return</a>"); }
        catch (SQLException ex) { send(e,500,"text/plain","Database error."); }
    }
}
