package vetcare.model;

public enum EspeciePorte {
    FELINO(1.0),
    CANINO_PEQUENO(1.2),
    CANINO_GRANDE(1.5),
    SILVESTRE(2.0);

    private final double fatorComplexidade;

    EspeciePorte(double fatorComplexidade) {
        this.fatorComplexidade = fatorComplexidade;
    }

    public double getFatorComplexidade() {
        return fatorComplexidade;
    }
}
