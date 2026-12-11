package vetcare.model;

public class Animal {
    private final Long codigo;
    private String nome;
    private String nomeTutor;
    private String cpfTutor;
    private String contatoTutor;
    private EspeciePorte especiePorte;
    private SituacaoCadastro situacao;

    public Animal(String nome, String nomeTutor, String cpfTutor, String contatoTutor, EspeciePorte especiePorte) {
        validarCamposCadastrais(nome, nomeTutor, cpfTutor, contatoTutor, especiePorte);
        this.codigo = null;
        this.nome = nome.trim();
        this.nomeTutor = nomeTutor.trim();
        this.cpfTutor = cpfTutor.trim();
        this.contatoTutor = contatoTutor.trim();
        this.especiePorte = especiePorte;
        this.situacao = SituacaoCadastro.ATIVO;
    }

    public Animal(Long codigo, String nome, String nomeTutor, String cpfTutor, String contatoTutor,
                  EspeciePorte especiePorte, SituacaoCadastro situacao) {
        if (codigo == null) {
            throw new IllegalArgumentException("O código do animal reconstruído não pode ser nulo.");
        }
        validarCamposCadastrais(nome, nomeTutor, cpfTutor, contatoTutor, especiePorte);
        if (situacao == null) {
            throw new IllegalArgumentException("A situação do cadastro não pode ser nula.");
        }
        this.codigo = codigo;
        this.nome = nome.trim();
        this.nomeTutor = nomeTutor.trim();
        this.cpfTutor = cpfTutor.trim();
        this.contatoTutor = contatoTutor.trim();
        this.especiePorte = especiePorte;
        this.situacao = situacao;
    }

    private static void validarCamposCadastrais(String nome, String nomeTutor, String cpfTutor,
                                                String contatoTutor, EspeciePorte especiePorte) {
        if (nome == null || nome.isBlank()) {
            throw new IllegalArgumentException("O nome do animal é obrigatório.");
        }
        if (nomeTutor == null || nomeTutor.isBlank()) {
            throw new IllegalArgumentException("O nome do tutor é obrigatório.");
        }
        if (cpfTutor == null || cpfTutor.isBlank()) {
            throw new IllegalArgumentException("O CPF do tutor é obrigatório.");
        }
        if (cpfTutor.trim().length() > 14) {
            throw new IllegalArgumentException("O CPF do tutor deve ter no máximo 14 caracteres.");
        }
        if (contatoTutor == null || contatoTutor.isBlank()) {
            throw new IllegalArgumentException("O contato do tutor é obrigatório.");
        }
        if (especiePorte == null) {
            throw new IllegalArgumentException("A espécie/porte do animal é obrigatória.");
        }
    }

    public void atualizarDadosCadastrais(String nome, String nomeTutor, String cpfTutor,
                                         String contatoTutor, EspeciePorte especiePorte) {
        if (this.situacao == SituacaoCadastro.INATIVO) {
            throw new IllegalStateException("Não é permitido alterar dados de um animal inativo.");
        }
        validarCamposCadastrais(nome, nomeTutor, cpfTutor, contatoTutor, especiePorte);
        this.nome = nome.trim();
        this.nomeTutor = nomeTutor.trim();
        this.cpfTutor = cpfTutor.trim();
        this.contatoTutor = contatoTutor.trim();
        this.especiePorte = especiePorte;
    }

    public void inativar() {
        if (this.situacao == SituacaoCadastro.INATIVO) {
            throw new IllegalStateException("O animal já se encontra inativo.");
        }
        this.situacao = SituacaoCadastro.INATIVO;
    }

    public Long getCodigo() {
        return codigo;
    }

    public String getNome() {
        return nome;
    }

    public String getNomeTutor() {
        return nomeTutor;
    }

    public String getCpfTutor() {
        return cpfTutor;
    }

    public String getContatoTutor() {
        return contatoTutor;
    }

    public EspeciePorte getEspeciePorte() {
        return especiePorte;
    }

    public SituacaoCadastro getSituacao() {
        return situacao;
    }
}
