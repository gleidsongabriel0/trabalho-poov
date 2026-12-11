package vetcare.dao;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Time;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import vetcare.model.Animal;
import vetcare.model.Baia;
import vetcare.model.EspeciePorte;
import vetcare.model.Internacao;
import vetcare.model.ProcedimentoRealizado;
import vetcare.model.SituacaoCadastro;
import vetcare.model.StatusInternacao;
import vetcare.model.TipoBaia;

public class InternacaoDAO {
    private static final String SELECT_BASE =
            "SELECT i.codigo AS int_codigo, i.veterinario_responsavel, i.data_entrada, i.hora_entrada, "
            + "i.data_saida, i.hora_saida, i.status AS int_status, i.valor_total_faturado, "
            + "a.codigo AS ani_codigo, a.nome AS ani_nome, a.nome_tutor, a.cpf_tutor, a.contato_tutor, "
            + "a.especie_porte, a.situacao AS ani_situacao, "
            + "b.codigo AS bai_codigo, b.identificacao AS bai_identificacao, b.tipo AS bai_tipo, "
            + "b.ocupada AS bai_ocupada, b.situacao AS bai_situacao "
            + "FROM internacao i "
            + "INNER JOIN animal a ON a.codigo = i.cod_animal "
            + "INNER JOIN baia b ON b.codigo = i.cod_baia ";

    private static final String SQL_EXISTE_ATIVA_POR_ANIMAL =
            "SELECT 1 FROM internacao WHERE cod_animal = ? AND status = 'ATIVA' LIMIT 1";

    private static final String SQL_INSERIR =
            "INSERT INTO internacao (cod_animal, cod_baia, veterinario_responsavel, data_entrada, "
            + "hora_entrada, status, valor_total_faturado) VALUES (?, ?, ?, ?, ?, ?, ?)";

    private static final String SQL_OCUPAR_BAIA =
            "UPDATE baia SET ocupada = TRUE WHERE codigo = ? AND ocupada = FALSE AND situacao = 'ATIVO'";

    private static final String SQL_ENCERRAR_INTERNACAO =
            "UPDATE internacao SET data_saida = ?, hora_saida = ?, status = ?, valor_total_faturado = ? "
            + "WHERE codigo = ? AND status = 'ATIVA' AND data_saida IS NULL";

    private static final String SQL_LIBERAR_BAIA =
            "UPDATE baia SET ocupada = FALSE WHERE codigo = ?";

    private static final String SQL_BUSCAR_POR_CODIGO =
            SELECT_BASE + "WHERE i.codigo = ?";

    private static final String SQL_LISTAR_ATIVAS =
            SELECT_BASE + "WHERE i.status = 'ATIVA' AND i.data_saida IS NULL "
            + "ORDER BY i.data_entrada ASC, i.hora_entrada ASC, i.codigo ASC";

    private static final String SQL_LISTAR_TODAS =
            SELECT_BASE + "ORDER BY i.data_entrada DESC, i.hora_entrada DESC, i.codigo DESC";

    private static final String SQL_PESQUISAR_CODIGO_ANIMAL_TUTOR =
            SELECT_BASE + "WHERE i.codigo = ? OR a.nome ILIKE ? OR a.nome_tutor ILIKE ? OR a.cpf_tutor ILIKE ? "
            + "ORDER BY CASE WHEN i.codigo = ? THEN 0 ELSE 1 END, i.data_entrada DESC, i.codigo DESC";

    private static final String SQL_PESQUISAR_ANIMAL_TUTOR =
            SELECT_BASE + "WHERE a.nome ILIKE ? OR a.nome_tutor ILIKE ? OR a.cpf_tutor ILIKE ? "
            + "ORDER BY i.data_entrada DESC, i.codigo DESC";

    private static final String SQL_POR_ENTRADA_INICIO =
            SELECT_BASE + "WHERE i.data_entrada >= ? ORDER BY i.data_entrada DESC, i.hora_entrada DESC";

    private static final String SQL_POR_ENTRADA_FIM =
            SELECT_BASE + "WHERE i.data_entrada <= ? ORDER BY i.data_entrada DESC, i.hora_entrada DESC";

    private static final String SQL_POR_ENTRADA_PERIODO =
            SELECT_BASE + "WHERE i.data_entrada BETWEEN ? AND ? ORDER BY i.data_entrada DESC, i.hora_entrada DESC";

    private static final String SQL_POR_SAIDA_INICIO =
            SELECT_BASE + "WHERE i.data_saida >= ? ORDER BY i.data_saida DESC, i.hora_saida DESC";

    private static final String SQL_POR_SAIDA_FIM =
            SELECT_BASE + "WHERE i.data_saida <= ? ORDER BY i.data_saida DESC, i.hora_saida DESC";

    private static final String SQL_POR_SAIDA_PERIODO =
            SELECT_BASE + "WHERE i.data_saida BETWEEN ? AND ? ORDER BY i.data_saida DESC, i.hora_saida DESC";

    private final ProcedimentoRealizadoDAO procedimentoDAO = new ProcedimentoRealizadoDAO();

    public boolean existeInternacaoAtivaPorAnimal(Long codAnimal) throws SQLException {
        try (Connection conn = ConexaoFactory.getConnection()) {
            return existeInternacaoAtivaPorAnimal(conn, codAnimal);
        }
    }

    private boolean existeInternacaoAtivaPorAnimal(Connection conn, Long codAnimal) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(SQL_EXISTE_ATIVA_POR_ANIMAL)) {
            ps.setLong(1, codAnimal);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public Internacao abrirInternacao(Internacao internacao) throws SQLException {
        try (Connection conn = ConexaoFactory.getConnection()) {
            conn.setAutoCommit(false);
            try {
                if (existeInternacaoAtivaPorAnimal(conn, internacao.getAnimal().getCodigo())) {
                    throw new IllegalStateException(
                            "Conflito detectado: este animal já possui uma internação ATIVA no sistema."
                    );
                }

                long codigoGerado;
                try (PreparedStatement psIns = conn.prepareStatement(SQL_INSERIR, Statement.RETURN_GENERATED_KEYS)) {
                    psIns.setLong(1, internacao.getAnimal().getCodigo());
                    psIns.setLong(2, internacao.getBaia().getCodigo());
                    psIns.setString(3, internacao.getVeterinarioResponsavel());
                    psIns.setDate(4, Date.valueOf(internacao.getDataEntrada()));
                    psIns.setTime(5, Time.valueOf(internacao.getHoraEntrada()));
                    psIns.setString(6, internacao.getStatus().name());
                    psIns.setBigDecimal(7, BigDecimal.valueOf(internacao.getValorTotalFaturado())
                            .setScale(2, RoundingMode.HALF_UP));
                    psIns.executeUpdate();

                    try (ResultSet rsKeys = psIns.getGeneratedKeys()) {
                        if (!rsKeys.next()) {
                            throw new SQLException("Falha ao obter o código gerado para a internação.");
                        }
                        codigoGerado = rsKeys.getLong(1);
                    }
                }

                try (PreparedStatement psBaia = conn.prepareStatement(SQL_OCUPAR_BAIA)) {
                    psBaia.setLong(1, internacao.getBaia().getCodigo());
                    int afetadas = psBaia.executeUpdate();
                    if (afetadas != 1) {
                        throw new IllegalStateException(
                                "Não foi possível ocupar a baia selecionada (já ocupada ou inativa)."
                        );
                    }
                }

                conn.commit();

                return buscarPorCodigo(conn, codigoGerado)
                        .orElseThrow(() -> new SQLException("Falha ao reconstruir a internação após o commit."));
            } catch (SQLException | RuntimeException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    public void encerrarInternacao(Internacao internacao) throws SQLException {
        if (internacao.getStatus() == StatusInternacao.ATIVA || internacao.getDataSaida() == null) {
            throw new IllegalArgumentException(
                    "A conta hospitalar deve ser fechada no objeto Internacao antes da persistência."
            );
        }

        try (Connection conn = ConexaoFactory.getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement psInt = conn.prepareStatement(SQL_ENCERRAR_INTERNACAO)) {
                    psInt.setDate(1, Date.valueOf(internacao.getDataSaida()));
                    psInt.setTime(2, Time.valueOf(internacao.getHoraSaida()));
                    psInt.setString(3, internacao.getStatus().name());
                    psInt.setBigDecimal(4, BigDecimal.valueOf(internacao.getValorTotalFaturado())
                            .setScale(2, RoundingMode.HALF_UP));
                    psInt.setLong(5, internacao.getCodigo());

                    int afetadasInt = psInt.executeUpdate();
                    if (afetadasInt != 1) {
                        throw new IllegalStateException(
                                "Não foi possível encerrar a internação (ela já foi encerrada ou não existe)."
                        );
                    }
                }

                try (PreparedStatement psBaia = conn.prepareStatement(SQL_LIBERAR_BAIA)) {
                    psBaia.setLong(1, internacao.getBaia().getCodigo());
                    int afetadasBaia = psBaia.executeUpdate();
                    if (afetadasBaia != 1) {
                        throw new SQLException("Falha ao liberar a baia associada à internação.");
                    }
                }

                conn.commit();
            } catch (SQLException | RuntimeException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    public Optional<Internacao> buscarPorCodigo(Long codigo) throws SQLException {
        try (Connection conn = ConexaoFactory.getConnection()) {
            return buscarPorCodigo(conn, codigo);
        }
    }

    private Optional<Internacao> buscarPorCodigo(Connection conn, Long codigo) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(SQL_BUSCAR_POR_CODIGO)) {
            ps.setLong(1, codigo);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(reconstruirInternacaoCompleta(conn, rs));
                }
                return Optional.empty();
            }
        }
    }

    public List<Internacao> listarAtivas() throws SQLException {
        List<Internacao> lista = new ArrayList<>();
        try (Connection conn = ConexaoFactory.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_LISTAR_ATIVAS);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(reconstruirInternacaoCompleta(conn, rs));
            }
        }
        return lista;
    }

    public List<Internacao> pesquisarPorAnimalOuTutor(String termo) throws SQLException {
        String texto = (termo == null) ? "" : termo.trim();
        String filtroLike = "%" + texto + "%";
        Long codigoPossivel = tentarConverterCodigo(texto);

        List<Internacao> lista = new ArrayList<>();
        try (Connection conn = ConexaoFactory.getConnection()) {
            if (codigoPossivel != null) {
                try (PreparedStatement ps = conn.prepareStatement(SQL_PESQUISAR_CODIGO_ANIMAL_TUTOR)) {
                    ps.setLong(1, codigoPossivel);
                    ps.setString(2, filtroLike);
                    ps.setString(3, filtroLike);
                    ps.setString(4, filtroLike);
                    ps.setLong(5, codigoPossivel);
                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) {
                            lista.add(reconstruirInternacaoCompleta(conn, rs));
                        }
                    }
                }
            } else {
                try (PreparedStatement ps = conn.prepareStatement(SQL_PESQUISAR_ANIMAL_TUTOR)) {
                    ps.setString(1, filtroLike);
                    ps.setString(2, filtroLike);
                    ps.setString(3, filtroLike);
                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) {
                            lista.add(reconstruirInternacaoCompleta(conn, rs));
                        }
                    }
                }
            }
        }
        return lista;
    }

    public List<Internacao> pesquisarPorDataEntrada(LocalDate dataInicial, LocalDate dataFinal) throws SQLException {
        return pesquisarPorPeriodo(
                dataInicial,
                dataFinal,
                SQL_LISTAR_TODAS,
                SQL_POR_ENTRADA_INICIO,
                SQL_POR_ENTRADA_FIM,
                SQL_POR_ENTRADA_PERIODO
        );
    }

    public List<Internacao> pesquisarPorDataSaida(LocalDate dataInicial, LocalDate dataFinal) throws SQLException {
        return pesquisarPorPeriodo(
                dataInicial,
                dataFinal,
                SQL_LISTAR_TODAS,
                SQL_POR_SAIDA_INICIO,
                SQL_POR_SAIDA_FIM,
                SQL_POR_SAIDA_PERIODO
        );
    }

    private List<Internacao> pesquisarPorPeriodo(LocalDate dataInicial, LocalDate dataFinal,
                                                 String sqlTodas, String sqlInicio,
                                                 String sqlFim, String sqlPeriodo) throws SQLException {
        List<Internacao> lista = new ArrayList<>();
        try (Connection conn = ConexaoFactory.getConnection()) {
            if (dataInicial == null && dataFinal == null) {
                try (PreparedStatement ps = conn.prepareStatement(sqlTodas);
                     ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        lista.add(reconstruirInternacaoCompleta(conn, rs));
                    }
                }
            } else if (dataInicial != null && dataFinal == null) {
                try (PreparedStatement ps = conn.prepareStatement(sqlInicio)) {
                    ps.setDate(1, Date.valueOf(dataInicial));
                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) {
                            lista.add(reconstruirInternacaoCompleta(conn, rs));
                        }
                    }
                }
            } else if (dataInicial == null) {
                try (PreparedStatement ps = conn.prepareStatement(sqlFim)) {
                    ps.setDate(1, Date.valueOf(dataFinal));
                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) {
                            lista.add(reconstruirInternacaoCompleta(conn, rs));
                        }
                    }
                }
            } else {
                try (PreparedStatement ps = conn.prepareStatement(sqlPeriodo)) {
                    ps.setDate(1, Date.valueOf(dataInicial));
                    ps.setDate(2, Date.valueOf(dataFinal));
                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) {
                            lista.add(reconstruirInternacaoCompleta(conn, rs));
                        }
                    }
                }
            }
        }
        return lista;
    }

    private Internacao reconstruirInternacaoCompleta(Connection conn, ResultSet rs) throws SQLException {
        Animal animal = new Animal(
                rs.getLong("ani_codigo"),
                rs.getString("ani_nome"),
                rs.getString("nome_tutor"),
                rs.getString("cpf_tutor"),
                rs.getString("contato_tutor"),
                EspeciePorte.valueOf(rs.getString("especie_porte")),
                SituacaoCadastro.valueOf(rs.getString("ani_situacao"))
        );

        Baia baia = new Baia(
                rs.getLong("bai_codigo"),
                rs.getString("bai_identificacao"),
                TipoBaia.valueOf(rs.getString("bai_tipo")),
                rs.getBoolean("bai_ocupada"),
                SituacaoCadastro.valueOf(rs.getString("bai_situacao"))
        );

        Long codInternacao = rs.getLong("int_codigo");
        Date dtSaidaSql = rs.getDate("data_saida");
        Time hrSaidaSql = rs.getTime("hora_saida");
        LocalDate dataSaida = (dtSaidaSql != null) ? dtSaidaSql.toLocalDate() : null;
        LocalTime horaSaida = (hrSaidaSql != null) ? hrSaidaSql.toLocalTime() : null;

        BigDecimal totalSql = rs.getBigDecimal("valor_total_faturado");
        double valorTotal = (totalSql != null) ? totalSql.doubleValue() : 0.0;

        List<ProcedimentoRealizado> procedimentos = procedimentoDAO.listarPorInternacao(
                conn,
                codInternacao,
                animal.getEspeciePorte().getFatorComplexidade()
        );

        return new Internacao(
                codInternacao,
                animal,
                baia,
                rs.getString("veterinario_responsavel"),
                rs.getDate("data_entrada").toLocalDate(),
                rs.getTime("hora_entrada").toLocalTime(),
                dataSaida,
                horaSaida,
                StatusInternacao.valueOf(rs.getString("int_status")),
                valorTotal,
                procedimentos
        );
    }

    private static Long tentarConverterCodigo(String texto) {
        if (texto == null || texto.isEmpty()) {
            return null;
        }
        for (int i = 0; i < texto.length(); i++) {
            if (!Character.isDigit(texto.charAt(i))) {
                return null;
            }
        }
        try {
            long val = Long.parseLong(texto);
            return (val > 0) ? val : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
