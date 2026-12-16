package dio.budgeting.application.output;

import java.math.BigDecimal;

/** Converte valores guardados em centavos para reais. */
public final class Reais {

    private Reais() {
    }

    /** Exemplo: 8000 centavos viram 80.00 reais; 1250 viram 12.50. */
    public static double fromCents(long cents) {
        return BigDecimal.valueOf(cents, 2).doubleValue();
    }
}
