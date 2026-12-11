package vetcare.dao;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

import vetcare.model.EspeciePorte;
import vetcare.model.ProcedimentoRealizado;
import vetcare.model.TipoProcedimento;

public class ProcedimentoRealizadoDAO {
    private static final String SQL_VERIFICAR_INTERNACAO_ATIVA =
            "SELECT status FROM internacao WHERE codigo = ?";

    private static final String SQL_INSERIR =
            "INSERT INTO procedimento_realizado (cod_internacao, tipo, descricao, data_hora, valor_base) "
            + "VALUES (?, ?, ?, ?, ?)";

    private static final String SQL_LISTAR_POR_INTERNACAO_COM_FATOR =
            "SELECT codigo, tipo, descricao, data_hora, valor_base "
            + "FROM procedimento_realizado WHERE cod_internacao = ? ORDER BY data_hora ASC, codigo ASC";

    private static final String SQL_LISTAR_POR_INTERNACAO_JOIN =
            "SELECT pr.codigo, pr.tipo, pr.descricao, pr.data_hora, pr.valor_base, a.especie_porte "
            + "FROM procedimento_realizado pr "
            + "INNER JOIN internacao i ON i.codigo = pr.cod_internacao "
            + "INNER JOIN animal a ON a.codigo = i.cod_animal "
            + "WHERE pr.cod_internacao = ? ORDER BY pr.data_hora ASC, pr.codigo ASC";

    public ProcedimentoRealizado inserir(Long codInternacao, ProcedimentoRealizado procedimento) throws SQLException {
        try (Connection conn = ConexaoFactory.getConnection()) {
            try (PreparedStatement psCheck = conn.prepareStatement(SQL_VERIFICAR_INTERNACAO_ATIVA)) {
                psCheck.setLong(1, codInternacao);
                try (ResultSet rsCheck = psCheck.executeQuery()) {
                    if (!rsCheck.next()) {
                        throw new IllegalArgumentException("Internação não encontrada no banco de dados.");
                    }
                    String statusAtual = rsCheck.getString("status");
                    if (!"ATIVA".equals(statusAtual)) {
                        throw new IllegalStateException(
                                "Não é permitido lançar procedimento em uma internação que não está ATIVA."
                        );
                    }
                }
            }

            try (PreparedStatement ps = conn.prepareStatement(SQL_INSERIR, Statement.RETURN_GENERATED_KEYS)) {
                ps.setLong(1, codInternacao);
                ps.setString(2, procedimento.getTipo().name());
                ps.setString(3, procedimento.getDescricao());
                ps.setTimestamp(4, Timestamp.valueOf(procedimento.getDataHora()));
                ps.setBigDecimal(5, BigDecimal.valueOf(procedimento.getValorBase()).setScale(2, RoundingMode.HALF_UP));
                ps.executeUpdate();

                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (!rs.next()) {
                        throw new SQLException("Falha ao obter o código gerado para o procedimento realizado.");
                    }
                    long codigoGerado = rs.getLong(1);
                    return new ProcedimentoRealizado(
                            codigoGerado,
                            procedimento.getTipo(),
                            procedimento.getDescricao(),
                            procedimento.getDataHora(),
                            procedimento.getValorBase(),
                            procedimento.getFatorAnimal()
                    );
                }
            }
        }
    }

    public List<ProcedimentoRealizado> listarPorInternacao(Long codInternacao) throws SQLException {
        List<ProcedimentoRealizado> lista = new ArrayList<>();
        try (Connection conn = ConexaoFactory.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_LISTAR_POR_INTERNACAO_JOIN)) {
            ps.setLong(1, codInternacao);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    double fator = EspeciePorte.valueOf(rs.getString("especie_porte")).getFatorComplexidade();
                    lista.add(new ProcedimentoRealizado(
                            rs.getLong("codigo"),
                            TipoProcedimento.valueOf(rs.getString("tipo")),
                            rs.getString("descricao"),
                            rs.getTimestamp("data_hora").toLocalDateTime(),
                            rs.getBigDecimal("valor_base").doubleValue(),
                            fator
                    ));
                }
            }
        }
        return lista;
    }

    List<ProcedimentoRealizado> listarPorInternacao(Connection conn, Long codInternacao, double fatorAnimal)
            throws SQLException {
        List<ProcedimentoRealizado> lista = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(SQL_LISTAR_POR_INTERNACAO_COM_FATOR)) {
            ps.setLong(1, codInternacao);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(new ProcedimentoRealizado(
                            rs.getLong("codigo"),
                            TipoProcedimento.valueOf(rs.getString("tipo")),
                            rs.getString("descricao"),
                            rs.getTimestamp("data_hora").toLocalDateTime(),
                            rs.getBigDecimal("valor_base").doubleValue(),
                            fatorAnimal
                    ));
                }
            }
        }
        return lista;
    }
}
