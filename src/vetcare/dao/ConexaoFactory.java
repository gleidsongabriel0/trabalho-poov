package vetcare.dao;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class ConexaoFactory {
    private static final String DEFAULT_URL = "jdbc:postgresql://localhost:5432/vetcare";
    private static final String DEFAULT_USER = "postgres";
    private static final String DEFAULT_PASSWORD = "12345";

    private ConexaoFactory() {
    }

    public static Connection getConnection() throws SQLException {
        String url = lerConfiguracao("VETCARE_DB_URL", DEFAULT_URL);
        String user = lerConfiguracao("VETCARE_DB_USER", DEFAULT_USER);
        String password = lerConfiguracao("VETCARE_DB_PASSWORD", DEFAULT_PASSWORD);
        return DriverManager.getConnection(url, user, password);
    }

    private static String lerConfiguracao(String chaveEnv, String padrao) {
        String valor = System.getenv(chaveEnv);
        return (valor == null || valor.isBlank()) ? padrao : valor.trim();
    }
}
