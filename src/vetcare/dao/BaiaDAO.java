package vetcare.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import vetcare.model.Baia;
import vetcare.model.SituacaoCadastro;
import vetcare.model.TipoBaia;

public class BaiaDAO {
    private static final String SQL_INSERIR =
            "INSERT INTO baia (identificacao, tipo, ocupada, situacao) VALUES (?, ?, ?, ?)";

    private static final String SQL_ATUALIZAR =
            "UPDATE baia SET identificacao = ?, tipo = ? WHERE codigo = ?";

    private static final String SQL_INATIVAR =
            "UPDATE baia SET situacao = ? WHERE codigo = ? AND ocupada = FALSE";

    private static final String SQL_BUSCAR_POR_CODIGO =
            "SELECT codigo, identificacao, tipo, ocupada, situacao FROM baia WHERE codigo = ?";

    private static final String SQL_BUSCAR_POR_IDENTIFICACAO_EXATA =
            "SELECT codigo, identificacao, tipo, ocupada, situacao FROM baia WHERE UPPER(identificacao) = UPPER(?)";

    private static final String SQL_BUSCAR_POR_IDENTIFICACAO =
            "SELECT codigo, identificacao, tipo, ocupada, situacao "
            + "FROM baia WHERE identificacao ILIKE ? ORDER BY identificacao ASC";

    private static final String SQL_LISTAR_LIVRES =
            "SELECT codigo, identificacao, tipo, ocupada, situacao "
            + "FROM baia WHERE ocupada = FALSE AND situacao = 'ATIVO' ORDER BY tipo ASC, identificacao ASC";

    private static final String SQL_LISTAR_LIVRES_POR_TIPO =
            "SELECT codigo, identificacao, tipo, ocupada, situacao "
            + "FROM baia WHERE ocupada = FALSE AND situacao = 'ATIVO' AND tipo = ? ORDER BY identificacao ASC";

    public Baia inserir(Baia baia) throws SQLException {
        try (Connection conn = ConexaoFactory.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_INSERIR, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, baia.getIdentificacao());
            ps.setString(2, baia.getTipo().name());
            ps.setBoolean(3, baia.isOcupada());
            ps.setString(4, baia.getSituacao().name());
            ps.executeUpdate();

            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (!rs.next()) {
                    throw new SQLException("Falha ao obter o código gerado para a baia.");
                }
                long codigoGerado = rs.getLong(1);
                return new Baia(
                        codigoGerado,
                        baia.getIdentificacao(),
                        baia.getTipo(),
                        baia.isOcupada(),
                        baia.getSituacao()
                );
            }
        }
    }

    public void atualizar(Baia baia) throws SQLException {
        try (Connection conn = ConexaoFactory.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_ATUALIZAR)) {
            ps.setString(1, baia.getIdentificacao());
            ps.setString(2, baia.getTipo().name());
            ps.setLong(3, baia.getCodigo());

            int afetadas = ps.executeUpdate();
            if (afetadas == 0) {
                throw new SQLException("Baia não encontrada para atualização.");
            }
        }
    }

    public void inativar(Baia baia) throws SQLException {
        try (Connection conn = ConexaoFactory.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_INATIVAR)) {
            ps.setString(1, SituacaoCadastro.INATIVO.name());
            ps.setLong(2, baia.getCodigo());

            int afetadas = ps.executeUpdate();
            if (afetadas == 0) {
                throw new IllegalStateException(
                        "Não foi possível inativar a baia (verifique se ela está ocupada ou se o código existe)."
                );
            }
        }
    }

    public Optional<Baia> buscarPorCodigo(Long codigo) throws SQLException {
        try (Connection conn = ConexaoFactory.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_BUSCAR_POR_CODIGO)) {
            ps.setLong(1, codigo);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(reconstruirBaia(rs));
                }
                return Optional.empty();
            }
        }
    }

    public Optional<Baia> buscarPorIdentificacaoExata(String identificacao) throws SQLException {
        try (Connection conn = ConexaoFactory.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_BUSCAR_POR_IDENTIFICACAO_EXATA)) {
            ps.setString(1, identificacao == null ? "" : identificacao.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(reconstruirBaia(rs));
                }
                return Optional.empty();
            }
        }
    }

    public List<Baia> buscarPorIdentificacao(String parteIdentificacao) throws SQLException {
        String filtro = "%" + (parteIdentificacao == null ? "" : parteIdentificacao.trim()) + "%";
        List<Baia> lista = new ArrayList<>();
        try (Connection conn = ConexaoFactory.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_BUSCAR_POR_IDENTIFICACAO)) {
            ps.setString(1, filtro);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(reconstruirBaia(rs));
                }
            }
        }
        return lista;
    }

    public List<Baia> listarLivres(TipoBaia filtroTipo) throws SQLException {
        List<Baia> lista = new ArrayList<>();
        if (filtroTipo == null) {
            try (Connection conn = ConexaoFactory.getConnection();
                 PreparedStatement ps = conn.prepareStatement(SQL_LISTAR_LIVRES);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(reconstruirBaia(rs));
                }
            }
        } else {
            try (Connection conn = ConexaoFactory.getConnection();
                 PreparedStatement ps = conn.prepareStatement(SQL_LISTAR_LIVRES_POR_TIPO)) {
                ps.setString(1, filtroTipo.name());
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        lista.add(reconstruirBaia(rs));
                    }
                }
            }
        }
        return lista;
    }

    static Baia reconstruirBaia(ResultSet rs) throws SQLException {
        return new Baia(
                rs.getLong("codigo"),
                rs.getString("identificacao"),
                TipoBaia.valueOf(rs.getString("tipo")),
                rs.getBoolean("ocupada"),
                SituacaoCadastro.valueOf(rs.getString("situacao"))
        );
    }
}
