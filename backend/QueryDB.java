import java.sql.*;

public class QueryDB {
    public static void main(String[] args) throws Exception {
        String url = "jdbc:h2:file:D:/01_Workspace/code/CPT202-Group-Work/backend/data/appdb;AUTO_SERVER=TRUE;MODE=MYSQL";
        try (Connection conn = DriverManager.getConnection(url, "sa", "")) {
            Statement stmt = conn.createStatement();
            
            System.out.println("--- Finding project titled '1' ---");
            ResultSet rs = stmt.executeQuery("SELECT project_code, title FROM project WHERE title = '1'");
            while(rs.next()) {
                String code = rs.getString("project_code");
                System.out.println("Found: Code=" + code + ", Title=" + rs.getString("title"));
                
                // Also need to handle potential foreign key constraints (e.g., applications, questions)
                // But for a just published project, it might be empty.
                // Let's delete it.
                Statement dStmt = conn.createStatement();
                dStmt.executeUpdate("DELETE FROM project_question WHERE project_code = '" + code + "'");
                int deleted = dStmt.executeUpdate("DELETE FROM project WHERE project_code = '" + code + "'");
                System.out.println("Deleted " + deleted + " project(s).");
            }
            
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
