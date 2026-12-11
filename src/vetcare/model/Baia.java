package vetcare.model;

public class Baia {
    private final Long codigo;
    private String identificacao;
    private TipoBaia tipo;
    private boolean ocupada;
    private SituacaoCadastro situacao;

    public Baia(String identificacao, TipoBaia tipo) {
        validarCamposCadastrais(identificacao, tipo);
        this.codigo = null;
        this.identificacao = identificacao.trim().toUpperCase();
        this.tipo = tipo;
        this.ocupada = false;
        this.situacao = SituacaoCadastro.ATIVO;
    }

    public Baia(Long codigo, String identificacao, TipoBaia tipo, boolean ocupada, SituacaoCadastro situacao) {
        if (codigo == null) {
            throw new IllegalArgumentException("O código da baia reconstruída não pode ser nulo.");
        }
        validarCamposCadastrais(identificacao, tipo);
        if (situacao == null) {
            throw new IllegalArgumentException("A situação da baia não pode ser nula.");
        }
        this.codigo = codigo;
        this.identificacao = identificacao.trim();
        this.tipo = tipo;
        this.ocupada = ocupada;
        this.situacao = situacao;
    }

    private static void validarCamposCadastrais(String identificacao, TipoBaia tipo) {
        if (identificacao == null || identificacao.isBlank()) {
            throw new IllegalArgumentException("A identificação da baia é obrigatória.");
        }
        if (identificacao.trim().length() > 30) {
            throw new IllegalArgumentException("A identificação da baia deve ter no máximo 30 caracteres.");
        }
        if (tipo == null) {
            throw new IllegalArgumentException("O tipo da baia é obrigatório.");
        }
    }

    public void atualizarDadosCadastrais(String identificacao, TipoBaia tipo) {
        if (this.situacao == SituacaoCadastro.INATIVO) {
            throw new IllegalStateException("Não é permitido alterar dados de uma baia inativa.");
        }
        validarCamposCadastrais(identificacao, tipo);
        this.identificacao = identificacao.trim().toUpperCase();
        this.tipo = tipo;
    }

    public void ocupar() {
        if (this.situacao != SituacaoCadastro.ATIVO) {
            throw new IllegalStateException("Não é possível ocupar uma baia inativa.");
        }
        if (this.ocupada) {
            throw new IllegalStateException("A baia já se encontra ocupada.");
        }
        this.ocupada = true;
    }

    public void liberar() {
        if (!this.ocupada) {
            throw new IllegalStateException("A baia já se encontra livre.");
        }
        this.ocupada = false;
    }

    public void inativar() {
        if (this.ocupada) {
            throw new IllegalStateException("Não é permitido inativar uma baia que está ocupada.");
        }
        if (this.situacao == SituacaoCadastro.INATIVO) {
            throw new IllegalStateException("A baia já se encontra inativa.");
        }
        this.situacao = SituacaoCadastro.INATIVO;
    }

    public Long getCodigo() {
        return codigo;
    }

    public String getIdentificacao() {
        return identificacao;
    }

    public TipoBaia getTipo() {
        return tipo;
    }

    public boolean isOcupada() {
        return ocupada;
    }

    public SituacaoCadastro getSituacao() {
        return situacao;
    }
}
