import java.sql.*;

public class ResetPassword {
    public static void main(String[] args) throws Exception {
        String url = "jdbc:mysql://localhost:3306/repair_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Shanghai";
        String user = "root";
        String pass = "root";
        String hash = "$2a$10$7JB720yubVSZvUI0rEqK/.VqGOZTH.ulu33dHOiBE8ByOhJIrdAu2";

        Class.forName("com.mysql.cj.jdbc.Driver");
        Connection conn = DriverManager.getConnection(url, user, pass);

        // Update admin password
        PreparedStatement ps = conn.prepareStatement("UPDATE sys_user SET password=? WHERE username='admin'");
        ps.setString(1, hash);
        int rows = ps.executeUpdate();
        System.out.println("Updated admin: " + rows + " row(s)");
        ps.close();

        // Update leader_zhang if exists
        ps = conn.prepareStatement("UPDATE sys_user SET password=? WHERE username='leader_zhang'");
        ps.setString(1, hash);
        rows = ps.executeUpdate();
        System.out.println("Updated leader_zhang: " + rows + " row(s)");
        ps.close();

        // Update worker_li if exists
        ps = conn.prepareStatement("UPDATE sys_user SET password=? WHERE username='worker_li'");
        ps.setString(1, hash);
        rows = ps.executeUpdate();
        System.out.println("Updated worker_li: " + rows + " row(s)");
        ps.close();

        conn.close();
        System.out.println("Done - all passwords set to 123456");
    }
}
