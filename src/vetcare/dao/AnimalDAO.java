package vetcare.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import vetcare.model.Animal;
import vetcare.model.EspeciePorte;
import vetcare.model.SituacaoCadastro;

public class AnimalDAO {
    private static final String SQL_INSERIR =
            "INSERT INTO animal (nome, nome_tutor, cpf_tutor, contato_tutor, especie_porte, situacao) "
            + "VALUES (?, ?, ?, ?, ?, ?)";

    private static final String SQL_ATUALIZAR =
            "UPDATE animal SET nome = ?, nome_tutor = ?, cpf_tutor = ?, contato_tutor = ?, especie_porte = ? "
            + "WHERE codigo = ?";

    private static final String SQL_VERIFICAR_INTERNACAO_ATIVA =
            "SELECT 1 FROM internacao WHERE cod_animal = ? AND status = 'ATIVA' LIMIT 1";

    private static final String SQL_INATIVAR =
            "UPDATE animal SET situacao = ? WHERE codigo = ?";

    private static final String SQL_BUSCAR_POR_CODIGO =
            "SELECT codigo, nome, nome_tutor, cpf_tutor, contato_tutor, especie_porte, situacao "
            + "FROM animal WHERE codigo = ?";

    private static final String SQL_BUSCAR_POR_NOME =
            "SELECT codigo, nome, nome_tutor, cpf_tutor, contato_tutor, especie_porte, situacao "
            + "FROM animal WHERE nome ILIKE ? ORDER BY nome ASC, codigo ASC";

    private static final String SQL_BUSCAR_POR_TUTOR_OU_CPF =
            "SELECT codigo, nome, nome_tutor, cpf_tutor, contato_tutor, especie_porte, situacao "
            + "FROM animal WHERE nome_tutor ILIKE ? OR cpf_tutor ILIKE ? ORDER BY nome ASC, codigo ASC";

    private static final String SQL_LISTAR_TODOS =
            "SELECT codigo, nome, nome_tutor, cpf_tutor, contato_tutor, especie_porte, situacao "
            + "FROM animal ORDER BY codigo ASC";

    public Animal inserir(Animal animal) throws SQLException {
        try (Connection conn = ConexaoFactory.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_INSERIR, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, animal.getNome());
            ps.setString(2, animal.getNomeTutor());
            ps.setString(3, animal.getCpfTutor());
            ps.setString(4, animal.getContatoTutor());
            ps.setString(5, animal.getEspeciePorte().name());
            ps.setString(6, animal.getSituacao().name());
            ps.executeUpdate();

            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (!rs.next()) {
                    throw new SQLException("Falha ao obter o código gerado para o animal.");
                }
                long codigoGerado = rs.getLong(1);
                return new Animal(
                        codigoGerado,
                        animal.getNome(),
                        animal.getNomeTutor(),
                        animal.getCpfTutor(),
                        animal.getContatoTutor(),
                        animal.getEspeciePorte(),
                        animal.getSituacao()
                );
            }
        }
    }

    public void atualizar(Animal animal) throws SQLException {
        try (Connection conn = ConexaoFactory.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_ATUALIZAR)) {
            ps.setString(1, animal.getNome());
            ps.setString(2, animal.getNomeTutor());
            ps.setString(3, animal.getCpfTutor());
            ps.setString(4, animal.getContatoTutor());
            ps.setString(5, animal.getEspeciePorte().name());
            ps.setLong(6, animal.getCodigo());

            int afetadas = ps.executeUpdate();
            if (afetadas == 0) {
                throw new SQLException("Animal não encontrado para atualização.");
            }
        }
    }

    public void inativar(Animal animal) throws SQLException {
        try (Connection conn = ConexaoFactory.getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement psCheck = conn.prepareStatement(SQL_VERIFICAR_INTERNACAO_ATIVA)) {
                    psCheck.setLong(1, animal.getCodigo());
                    try (ResultSet rs = psCheck.executeQuery()) {
                        if (rs.next()) {
                            throw new IllegalStateException(
                                    "Não é permitido inativar um animal que possui uma internação ATIVA."
                            );
                        }
                    }
                }

                try (PreparedStatement psUpd = conn.prepareStatement(SQL_INATIVAR)) {
                    psUpd.setString(1, SituacaoCadastro.INATIVO.name());
                    psUpd.setLong(2, animal.getCodigo());
                    int afetadas = psUpd.executeUpdate();
                    if (afetadas == 0) {
                        throw new SQLException("Animal não encontrado para inativação.");
                    }
                }

                conn.commit();
            } catch (SQLException | RuntimeException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    public Optional<Animal> buscarPorCodigo(Long codigo) throws SQLException {
        try (Connection conn = ConexaoFactory.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_BUSCAR_POR_CODIGO)) {
            ps.setLong(1, codigo);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(reconstruirAnimal(rs));
                }
                return Optional.empty();
            }
        }
    }

    public List<Animal> buscarPorNome(String parteNome) throws SQLException {
        String filtro = "%" + (parteNome == null ? "" : parteNome.trim()) + "%";
        List<Animal> lista = new ArrayList<>();
        try (Connection conn = ConexaoFactory.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_BUSCAR_POR_NOME)) {
            ps.setString(1, filtro);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(reconstruirAnimal(rs));
                }
            }
        }
        return lista;
    }

    public List<Animal> buscarPorTutorOuCpf(String termo) throws SQLException {
        String filtro = "%" + (termo == null ? "" : termo.trim()) + "%";
        List<Animal> lista = new ArrayList<>();
        try (Connection conn = ConexaoFactory.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_BUSCAR_POR_TUTOR_OU_CPF)) {
            ps.setString(1, filtro);
            ps.setString(2, filtro);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(reconstruirAnimal(rs));
                }
            }
        }
        return lista;
    }

    public List<Animal> listarTodos() throws SQLException {
        List<Animal> lista = new ArrayList<>();
        try (Connection conn = ConexaoFactory.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_LISTAR_TODOS);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(reconstruirAnimal(rs));
            }
        }
        return lista;
    }

    static Animal reconstruirAnimal(ResultSet rs) throws SQLException {
        return new Animal(
                rs.getLong("codigo"),
                rs.getString("nome"),
                rs.getString("nome_tutor"),
                rs.getString("cpf_tutor"),
                rs.getString("contato_tutor"),
                EspeciePorte.valueOf(rs.getString("especie_porte")),
                SituacaoCadastro.valueOf(rs.getString("situacao"))
        );
    }
}
